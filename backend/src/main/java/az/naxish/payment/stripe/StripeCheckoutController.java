package az.naxish.payment.stripe;

import az.naxish.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(name = "app.payment.provider", havingValue = "stripe")
@RequiredArgsConstructor
public class StripeCheckoutController {

    private final StripeSessionCompletion completion;

    @PostMapping("/api/v1/payments/stripe/sessions/{sessionId}/confirmation")
    public void confirm(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable String sessionId) {
        completion.confirm(user, sessionId);
    }
}
