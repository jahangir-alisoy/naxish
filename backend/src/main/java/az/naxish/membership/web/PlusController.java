package az.naxish.membership.web;

import az.naxish.membership.PlusCheckoutDto;
import az.naxish.membership.PlusPlanDto;
import az.naxish.membership.PlusSubscriptionService;
import az.naxish.membership.code.GiftCheckoutDto;
import az.naxish.membership.code.GiftDto;
import az.naxish.membership.code.PlusCodeService;
import az.naxish.membership.code.PromoPreviewDto;
import az.naxish.security.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/me/plus")
@RequiredArgsConstructor
public class PlusController {

    private final PlusSubscriptionService subscriptions;
    private final PlusCodeService codes;

    @GetMapping
    public PlusPlanDto plan(@AuthenticationPrincipal AuthenticatedUser user) {
        return subscriptions.plan(user.userId());
    }

    @PostMapping("/checkout")
    public PlusCheckoutDto checkout(@AuthenticationPrincipal AuthenticatedUser user,
                                    @RequestBody(required = false) @Valid CheckoutRequest request) {
        return subscriptions.checkout(user, request == null ? null : request.code());
    }

    @PostMapping("/codes/preview")
    public PromoPreviewDto preview(@AuthenticationPrincipal AuthenticatedUser user, @RequestBody @Valid CodeRequest request) {
        return codes.preview(user, request.code());
    }

    @PostMapping("/codes/redeem")
    public PlusPlanDto redeem(@AuthenticationPrincipal AuthenticatedUser user, @RequestBody @Valid CodeRequest request) {
        codes.redeem(user, request.code());
        return subscriptions.plan(user.userId());
    }

    @PostMapping("/gifts/checkout")
    public GiftCheckoutDto giftCheckout(@AuthenticationPrincipal AuthenticatedUser user) {
        return codes.giftCheckout(user);
    }

    @GetMapping("/gifts")
    public List<GiftDto> gifts(@AuthenticationPrincipal AuthenticatedUser user) {
        return codes.gifts(user.userId());
    }

    public record CheckoutRequest(@Size(max = 40) String code) {
    }

    public record CodeRequest(@NotBlank @Size(max = 40) String code) {
    }
}
