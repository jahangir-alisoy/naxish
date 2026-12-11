package az.naxish.membership.web;

import az.naxish.membership.PlusCheckoutDto;
import az.naxish.membership.PlusPlanDto;
import az.naxish.membership.PlusSubscriptionService;
import az.naxish.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/plus")
@RequiredArgsConstructor
public class PlusController {

    private final PlusSubscriptionService subscriptions;

    @GetMapping
    public PlusPlanDto plan(@AuthenticationPrincipal AuthenticatedUser user) {
        return subscriptions.plan(user.userId());
    }

    @PostMapping("/checkout")
    public PlusCheckoutDto checkout(@AuthenticationPrincipal AuthenticatedUser user) {
        return subscriptions.checkout(user);
    }
}
