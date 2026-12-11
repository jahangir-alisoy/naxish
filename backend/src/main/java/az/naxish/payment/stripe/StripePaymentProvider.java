package az.naxish.payment.stripe;

import az.naxish.payment.Payment;
import az.naxish.payment.PaymentProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "stripe")
@RequiredArgsConstructor
public class StripePaymentProvider implements PaymentProvider {

    private final StripeGateway gateway;

    @Override
    public String code() {
        return "STRIPE";
    }

    @Override
    public String mode() {
        return "STRIPE";
    }

    @Override
    public String createPaymentReference(String orderNumber, BigDecimal amount) {
        return "stripe-pending-" + UUID.randomUUID();
    }

    @Override
    public RefundResult refund(Payment payment, BigDecimal amount) {
        StripeGateway.RefundOutcome outcome = gateway.refund(payment.providerReference(), amount, UUID.randomUUID().toString());
        return new RefundResult(outcome.succeeded(), outcome.reference());
    }
}
