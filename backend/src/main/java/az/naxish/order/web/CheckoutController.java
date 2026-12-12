package az.naxish.order.web;

import az.naxish.catalog.ViewerResolver;
import az.naxish.common.error.ApiException;
import az.naxish.common.error.ErrorCode;
import az.naxish.order.CheckoutService;
import az.naxish.order.OrderPaymentService;
import az.naxish.order.dto.CheckoutRequest;
import az.naxish.order.dto.OrderDto;
import az.naxish.order.dto.PaymentStartDto;
import az.naxish.order.dto.QuoteDto;
import az.naxish.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

@Slf4j
@RestController
@RequestMapping("/api/v1/checkout")
@RequiredArgsConstructor
public class CheckoutController {

    private final CheckoutService checkout;
    private final OrderPaymentService payments;
    private final ViewerResolver viewers;

    @PostMapping("/quote")
    public QuoteDto quote(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody CheckoutRequest request) {
        return checkout.quote(viewers.resolve(user), request.pointsToRedeem());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentStartDto place(@AuthenticationPrincipal AuthenticatedUser user, @RequestHeader("Idempotency-Key") String idempotencyKey,
                                 @Valid @RequestBody CheckoutRequest request) {
        if (!user.emailVerified()) {
            throw ApiException.of(ErrorCode.EMAIL_NOT_VERIFIED);
        }
        Locale locale = LocaleContextHolder.getLocale();
        OrderDto order = checkout.place(viewers.resolve(user), request.pointsToRedeem(), idempotencyKey);
        try {
            return payments.start(user, order.id(), locale);
        } catch (RuntimeException exception) {
            log.warn("Payment could not start for order {}", order.id(), exception);
            return new PaymentStartDto(order, null);
        }
    }
}
