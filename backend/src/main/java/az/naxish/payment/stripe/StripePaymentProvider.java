package az.naxish.payment.stripe;

import az.naxish.common.config.AppProperties;
import az.naxish.payment.HostedCheckout;
import az.naxish.payment.Payment;
import az.naxish.payment.PaymentProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "stripe")
@RequiredArgsConstructor
public class StripePaymentProvider implements PaymentProvider {

    private static final Duration MIN_SESSION_LIFETIME = Duration.ofMinutes(31);
    private static final String SESSION_ID_PARAMETER = "session_id={CHECKOUT_SESSION_ID}";

    private final StripeGateway gateway;
    private final AppProperties properties;
    private final Clock clock;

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
    public Optional<String> hostedCheckoutUrl(HostedCheckout checkout) {
        String returnUrl = properties.publicBaseUrl().replaceAll("/+$", "") + checkout.returnPath();
        String successUrl = returnUrl + (returnUrl.contains("?") ? "&" : "?") + SESSION_ID_PARAMETER;
        Instant earliest = clock.instant().plus(MIN_SESSION_LIFETIME);
        Instant expiresAt = checkout.expiresAt() != null && checkout.expiresAt().isAfter(earliest) ? checkout.expiresAt() : earliest;
        return Optional.of(gateway.createCheckoutUrl(new StripeCheckoutRequest(checkout.productName(), checkout.amount(),
                checkout.customerEmail(), checkout.metadata(), successUrl, returnUrl, expiresAt)));
    }

    @Override
    public RefundResult refund(Payment payment, BigDecimal amount) {
        StripeGateway.RefundOutcome outcome = gateway.refund(payment.providerReference(), amount, UUID.randomUUID().toString());
        return new RefundResult(outcome.succeeded(), outcome.reference());
    }
}
