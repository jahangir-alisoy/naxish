package az.naxish.payment.stripe;

import az.naxish.common.error.ApiException;
import az.naxish.membership.PlusSubscriptionService;
import az.naxish.membership.code.PlusCodeService;
import az.naxish.order.OrderLifecycleService;
import az.naxish.order.domain.OrderRepository;
import az.naxish.payment.CheckoutMetadata;
import az.naxish.payment.PaymentRepository;
import az.naxish.security.AuthenticatedUser;
import com.stripe.model.checkout.Session;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "stripe")
@RequiredArgsConstructor
public class StripeSessionCompletion {

    private final StripeGateway gateway;
    private final OrderLifecycleService lifecycle;
    private final PlusSubscriptionService plusSubscriptions;
    private final PlusCodeService plusCodes;
    private final PaymentRepository payments;
    private final OrderRepository orders;

    public void confirm(AuthenticatedUser user, String sessionId) {
        Session session = gateway.retrieveSession(sessionId);
        if (!belongsTo(session.getMetadata(), user.userId())) {
            throw ApiException.notFound();
        }
        complete(session);
    }

    public void complete(Session session) {
        if (!"paid".equals(session.getPaymentStatus())) {
            return;
        }
        if (!accept(session)) {
            gateway.refund(session.getPaymentIntent(), null, "full-refund-" + session.getPaymentIntent());
        }
    }

    private boolean accept(Session session) {
        Map<String, String> metadata = session.getMetadata();
        String paymentIntentId = session.getPaymentIntent();
        BigDecimal amount = session.getAmountTotal() == null ? null : BigDecimal.valueOf(session.getAmountTotal(), 2);
        return switch (metadata.getOrDefault(CheckoutMetadata.PURPOSE, "")) {
            case CheckoutMetadata.ORDER -> lifecycle.confirmProviderPayment(uuid(metadata, CheckoutMetadata.PAYMENT_ID), paymentIntentId);
            case CheckoutMetadata.PLUS -> plusSubscriptions.completeProviderPurchase(uuid(metadata, CheckoutMetadata.USER_ID), paymentIntentId,
                    amount, uuid(metadata, CheckoutMetadata.PROMO_CODE_ID));
            case CheckoutMetadata.GIFT -> plusCodes.completeGiftPurchase(uuid(metadata, CheckoutMetadata.USER_ID), paymentIntentId, amount);
            default -> true;
        };
    }

    private boolean belongsTo(Map<String, String> metadata, UUID userId) {
        if (CheckoutMetadata.ORDER.equals(metadata.get(CheckoutMetadata.PURPOSE))) {
            return payments.findById(uuid(metadata, CheckoutMetadata.PAYMENT_ID))
                    .flatMap(payment -> orders.findById(payment.orderId()))
                    .filter(order -> order.userId().equals(userId))
                    .isPresent();
        }
        return userId.equals(uuid(metadata, CheckoutMetadata.USER_ID));
    }

    private static UUID uuid(Map<String, String> metadata, String key) {
        String value = metadata.get(key);
        return value == null || value.isBlank() ? null : UUID.fromString(value);
    }
}
