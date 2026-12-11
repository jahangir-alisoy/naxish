package az.naxish.order;

import az.naxish.cart.CartService;
import az.naxish.catalog.InventoryService;
import az.naxish.catalog.OfferCatalog;
import az.naxish.catalog.OfferPopularityService;
import az.naxish.catalog.domain.PartnerProduct;
import az.naxish.catalog.domain.PartnerProductRepository;
import az.naxish.common.crypto.SecureCodes;
import az.naxish.common.error.ApiException;
import az.naxish.common.error.ErrorCode;
import az.naxish.loyalty.PointsService;
import az.naxish.order.domain.Order;
import az.naxish.order.domain.OrderItem;
import az.naxish.order.domain.OrderItemComponent;
import az.naxish.order.domain.OrderRepository;
import az.naxish.order.domain.OrderStatus;
import az.naxish.order.domain.Redemption;
import az.naxish.order.domain.RedemptionRepository;
import az.naxish.order.dto.OrderDto;
import az.naxish.order.dto.SandboxConfirmationRequest;
import az.naxish.order.event.OrderFulfilledEvent;
import az.naxish.payment.Payment;
import az.naxish.payment.PaymentProvider;
import az.naxish.payment.PaymentRepository;
import az.naxish.payment.PaymentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderLifecycleService {

    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final RedemptionRepository redemptions;
    private final PartnerProductRepository products;
    private final InventoryService inventory;
    private final PointsService points;
    private final CartService carts;
    private final OfferCatalog catalog;
    private final OfferPopularityService popularity;
    private final PaymentProvider paymentProvider;
    private final OrderViewAssembler views;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    @Transactional
    public OrderDto confirmSandboxPayment(UUID userId, UUID paymentId, SandboxConfirmationRequest.Outcome outcome, Locale locale) {
        if (!"SANDBOX".equals(paymentProvider.mode())) {
            throw ApiException.notFound();
        }
        Payment payment = payments.findById(paymentId).orElseThrow(ApiException::notFound);
        Order order = orders.findForUpdate(payment.orderId()).filter(candidate -> candidate.userId().equals(userId))
                .orElseThrow(ApiException::notFound);
        boolean success = outcome == SandboxConfirmationRequest.Outcome.SUCCEEDED;
        if (payment.status() != PaymentStatus.PENDING) {
            boolean alreadyDone = (success && payment.status() == PaymentStatus.CAPTURED) || (!success && payment.status() == PaymentStatus.FAILED);
            if (alreadyDone) {
                return views.toDto(order, locale);
            }
            throw ApiException.of(ErrorCode.ORDER_STATE_INVALID);
        }
        Instant now = clock.instant();
        if (order.status() != OrderStatus.PENDING_PAYMENT || !now.isBefore(order.expiresAt())) {
            throw ApiException.of(ErrorCode.ORDER_STATE_INVALID);
        }
        if (success) {
            fulfill(order, payment, now);
        } else {
            payment.fail("SANDBOX_DECLINED", now);
            release(order, now, "PAYMENT_FAILED");
        }
        return views.toDto(order, locale);
    }

    @Transactional
    public boolean confirmProviderPayment(UUID paymentId, String providerReference) {
        Payment payment = payments.findById(paymentId).orElseThrow(ApiException::notFound);
        if (payment.status() == PaymentStatus.CAPTURED) {
            return providerReference.equals(payment.providerReference());
        }
        Order order = orders.findForUpdate(payment.orderId()).orElseThrow(ApiException::notFound);
        if (payment.status() != PaymentStatus.PENDING || order.status() != OrderStatus.PENDING_PAYMENT) {
            return false;
        }
        payment.assignProviderReference(providerReference);
        fulfill(order, payment, clock.instant());
        return true;
    }

    @Transactional
    public OrderDto cancelByCustomer(UUID userId, UUID orderId, Locale locale) {
        Order order = orders.findForUpdate(orderId).filter(candidate -> candidate.userId().equals(userId))
                .orElseThrow(ApiException::notFound);
        if (order.status() != OrderStatus.PENDING_PAYMENT) {
            throw ApiException.of(ErrorCode.ORDER_STATE_INVALID);
        }
        Instant now = clock.instant();
        payments.findByOrderId(orderId).ifPresent(payment -> payment.abandon(now));
        release(order, now, "CUSTOMER_CANCELLED");
        return views.toDto(order, locale);
    }

    @Transactional
    public int expireDuePending(int batchSize) {
        Instant now = clock.instant();
        List<UUID> ids = orders.lockExpiredPending(now, batchSize);
        for (UUID id : ids) {
            Order order = orders.findById(id).orElseThrow();
            payments.findByOrderId(id).ifPresent(payment -> payment.abandon(now));
            release(order, now, "RESERVATION_EXPIRED");
        }
        return ids.size();
    }

    private void fulfill(Order order, Payment payment, Instant now) {
        payment.capture(now);
        inventory.sellAll(componentQuantities(order), order.getId());
        Set<UUID> productIds = order.items().stream().flatMap(item -> item.components().stream())
                .map(OrderItemComponent::productId).collect(Collectors.toSet());
        Map<UUID, PartnerProduct> productMap = products.findAllById(productIds).stream()
                .collect(Collectors.toMap(PartnerProduct::getId, Function.identity()));
        for (OrderItem item : order.items()) {
            for (OrderItemComponent component : item.components()) {
                PartnerProduct product = productMap.get(component.productId());
                for (int unit = 0; unit < component.quantity(); unit++) {
                    item.addRedemption(new Redemption(item, product.getId(), uniqueCode(), product.validFrom(), product.validUntil(), now));
                }
            }
        }
        order.markFulfilled(now);
        orders.saveAndFlush(order);
        catalog.evict();
        popularity.evict();
        events.publishEvent(new OrderFulfilledEvent(order.getId(), order.userId(), now));
    }

    private void release(Order order, Instant now, String reason) {
        inventory.releaseAll(componentQuantities(order), order.getId());
        points.reverseOrderRedemption(order.getId());
        if ("RESERVATION_EXPIRED".equals(reason)) {
            order.expire(now);
        } else {
            order.cancel(reason, now);
        }
        if (!"RESERVATION_EXPIRED".equals(reason)) {
            carts.restore(order.userId(), order.items().stream()
                    .map(item -> new CartService.RestoredItem(item.offerId(), item.quantity(), item.unitPrice(), item.recommendationRequestId()))
                    .toList());
        }
        catalog.evict();
    }

    private static Map<UUID, Integer> componentQuantities(Order order) {
        Map<UUID, Integer> quantities = new HashMap<>();
        order.items().forEach(item -> item.components()
                .forEach(component -> quantities.merge(component.productId(), component.quantity(), Integer::sum)));
        return quantities;
    }

    private String uniqueCode() {
        String code = SecureCodes.crockford(12);
        while (redemptions.existsByCode(code)) {
            code = SecureCodes.crockford(12);
        }
        return code;
    }
}
