package az.naxish.order;

import az.naxish.audit.AuditService;
import az.naxish.catalog.InventoryService;
import az.naxish.catalog.OfferCatalog;
import az.naxish.catalog.domain.PartnerProduct;
import az.naxish.catalog.domain.PartnerProductRepository;
import az.naxish.common.error.ApiException;
import az.naxish.common.error.ErrorCode;
import az.naxish.common.money.Amounts;
import az.naxish.loyalty.PointsService;
import az.naxish.order.domain.Order;
import az.naxish.order.domain.OrderItem;
import az.naxish.order.domain.OrderItemComponent;
import az.naxish.order.domain.OrderRepository;
import az.naxish.order.domain.OrderStatus;
import az.naxish.order.domain.Redemption;
import az.naxish.order.domain.Refund;
import az.naxish.order.domain.RefundRepository;
import az.naxish.order.dto.OrderDto;
import az.naxish.order.event.OrderRefundedEvent;
import az.naxish.payment.Payment;
import az.naxish.payment.PaymentProvider;
import az.naxish.payment.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RefundService {

    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final RefundRepository refunds;
    private final PartnerProductRepository products;
    private final PaymentProvider paymentProvider;
    private final InventoryService inventory;
    private final PointsService points;
    private final RefundPolicy policy;
    private final OrderViewAssembler views;
    private final OfferCatalog catalog;
    private final AuditService audit;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    @Transactional
    public OrderDto refundByCustomer(UUID userId, UUID orderId, List<UUID> itemIds, String reason, Locale locale) {
        Order order = orders.findForUpdate(orderId).filter(candidate -> candidate.userId().equals(userId)).orElseThrow(ApiException::notFound);
        refund(order, itemIds, reason == null || reason.isBlank() ? "CUSTOMER_REQUEST" : reason.strip(), userId);
        return views.toDto(order, locale);
    }

    private void refund(Order order, List<UUID> requestedItemIds, String reason, UUID actorId) {
        Instant now = clock.instant();
        Set<UUID> productIds = order.items().stream().flatMap(item -> item.redemptions().stream()).map(Redemption::productId)
                .collect(Collectors.toSet());
        Map<UUID, PartnerProduct> productMap = products.findAllById(productIds).stream()
                .collect(Collectors.toMap(PartnerProduct::getId, Function.identity()));
        boolean explicit = requestedItemIds != null && !requestedItemIds.isEmpty();
        List<OrderItem> candidates = order.items().stream()
                .filter(item -> !explicit || requestedItemIds.contains(item.getId()))
                .toList();
        if (explicit && candidates.size() != requestedItemIds.size()) {
            throw ApiException.notFound();
        }
        List<OrderItem> eligible = candidates.stream()
                .filter(item -> policy.blockReason(order, item, productMap, now) == null)
                .toList();
        if (eligible.isEmpty() || (explicit && eligible.size() != candidates.size())) {
            throw ApiException.of(ErrorCode.REFUND_NOT_ALLOWED);
        }
        Payment payment = payments.findByOrderId(order.getId()).orElseThrow(() -> ApiException.of(ErrorCode.ORDER_STATE_INVALID));
        BigDecimal amount = Amounts.scale(eligible.stream().map(OrderItem::cashPaid).reduce(BigDecimal.ZERO, BigDecimal::add));
        PaymentProvider.RefundResult result = amount.signum() == 0 ? new PaymentProvider.RefundResult(true, null)
                : paymentProvider.refund(payment, amount);
        if (!result.succeeded()) {
            refunds.save(new Refund(order.getId(), payment.getId(), amount, reason, actorId, "FAILED", result.reference(), now));
            throw ApiException.of(ErrorCode.REFUND_NOT_ALLOWED);
        }
        payment.recordRefund(amount, now);
        for (OrderItem item : eligible) {
            item.markRefunded();
            item.redemptions().forEach(redemption -> redemption.voidCode(now));
            for (OrderItemComponent component : item.components()) {
                PartnerProduct product = productMap.get(component.productId());
                if (product != null && product.restockOnRefund()) {
                    inventory.restock(component.productId(), component.quantity(), order.getId());
                }
            }
            points.reverseForItem(item);
            points.returnRedeemedPointsForItem(order, item);
        }
        order.recordRefund(now);
        refunds.save(new Refund(order.getId(), payment.getId(), amount, reason, actorId, "SUCCEEDED", result.reference(), now));
        orders.saveAndFlush(order);
        catalog.evict();
        events.publishEvent(new OrderRefundedEvent(order.getId(), order.userId(), eligible.stream().map(OrderItem::getId).toList(),
                order.fulfilledAt(), order.status() == OrderStatus.REFUNDED));
    }
}
