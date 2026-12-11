package az.naxish.order;

import az.naxish.order.dto.OrderDto;
import az.naxish.order.dto.PaymentStartDto;
import az.naxish.payment.CheckoutMetadata;
import az.naxish.payment.HostedCheckout;
import az.naxish.payment.PaymentProvider;
import az.naxish.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderPaymentService {

    private final OrderQueryService queries;
    private final OrderLifecycleService lifecycle;
    private final PaymentProvider paymentProvider;

    public PaymentStartDto start(AuthenticatedUser user, UUID orderId, Locale locale) {
        OrderDto order = queries.get(user.userId(), orderId, locale);
        if (!order.awaitingPayment() || order.payment() == null) {
            return new PaymentStartDto(order, null);
        }
        BigDecimal amount = new BigDecimal(order.payment().amount().amount());
        Optional<String> url = amount.signum() == 0 ? Optional.empty() : paymentProvider.hostedCheckoutUrl(new HostedCheckout(
                order.orderNumber(), amount, user.email(),
                Map.of(CheckoutMetadata.PURPOSE, CheckoutMetadata.ORDER,
                        CheckoutMetadata.PAYMENT_ID, order.payment().id().toString(),
                        CheckoutMetadata.USER_ID, user.userId().toString()),
                "/orders/" + orderId, order.expiresAt()));
        if (url.isPresent()) {
            return new PaymentStartDto(order, url.get());
        }
        lifecycle.completeWithoutProvider(user.userId(), orderId);
        return new PaymentStartDto(queries.get(user.userId(), orderId, locale), null);
    }
}
