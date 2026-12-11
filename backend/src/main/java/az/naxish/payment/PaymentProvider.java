package az.naxish.payment;

import java.math.BigDecimal;
import java.util.Optional;

public interface PaymentProvider {

    String code();

    String mode();

    String createPaymentReference(String orderNumber, BigDecimal amount);

    Optional<String> hostedCheckoutUrl(HostedCheckout checkout);

    RefundResult refund(Payment payment, BigDecimal amount);

    record RefundResult(boolean succeeded, String reference) {
    }
}
