package az.naxish.membership;

import az.naxish.audit.AuditService;
import az.naxish.common.error.ApiException;
import az.naxish.common.error.ErrorCode;
import az.naxish.common.money.Amounts;
import az.naxish.common.money.MoneyDto;
import az.naxish.membership.code.PlusCodeService;
import az.naxish.membership.code.PromoCode;
import az.naxish.payment.CheckoutMetadata;
import az.naxish.payment.HostedCheckout;
import az.naxish.payment.PaymentProvider;
import az.naxish.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlusSubscriptionService {

    private final MembershipPlanRepository plans;
    private final MembershipPurchaseRepository purchases;
    private final MembershipService membershipService;
    private final PlusCodeService codes;
    private final PaymentProvider paymentProvider;
    private final AuditService audit;
    private final TransactionTemplate transactions;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PlusPlanDto plan(UUID userId) {
        MembershipPlan plan = plusPlan();
        MembershipStatus status = membershipService.current(userId);
        return new PlusPlanDto(MoneyDto.of(plan.price() == null ? BigDecimal.ZERO : plan.price()), plan.billingDuration().toDays(),
                plan.isForSale(), plan.isForSale() && MembershipService.canExtend(status), status.plan().name(), status.source().name(),
                status.endsAt());
    }

    public PlusCheckoutDto checkout(AuthenticatedUser user, String code) {
        MembershipPlan plan = purchasablePlan(user);
        PromoCode promo = code == null || code.isBlank() ? null : codes.discountFor(user.userId(), code);
        BigDecimal price = promo == null ? Amounts.scale(plan.price()) : PlusCodeService.discounted(Amounts.scale(plan.price()), promo);
        UUID promoId = promo == null ? null : promo.getId();
        Map<String, String> metadata = new HashMap<>(Map.of(CheckoutMetadata.PURPOSE, CheckoutMetadata.PLUS,
                CheckoutMetadata.USER_ID, user.userId().toString()));
        if (promoId != null) {
            metadata.put(CheckoutMetadata.PROMO_CODE_ID, promoId.toString());
        }
        Optional<String> url = price.signum() == 0 ? Optional.empty()
                : paymentProvider.hostedCheckoutUrl(new HostedCheckout("Naxış Plus", price, user.email(), metadata, "/plus", null));
        if (url.isEmpty()) {
            transactions.executeWithoutResult(status -> grant(user.userId(), purchasablePlan(user), price, null, promoId));
        }
        return new PlusCheckoutDto(plan(user.userId()), url.orElse(null));
    }

    @Transactional
    public boolean completeProviderPurchase(UUID userId, String providerReference, BigDecimal amount, UUID promoCodeId) {
        if (purchases.existsByProviderReference(providerReference)) {
            return true;
        }
        MembershipPlan plan = plusPlan();
        if (!plan.isForSale() || !MembershipService.canExtend(membershipService.current(userId))) {
            return false;
        }
        grant(userId, plan, amount == null ? Amounts.scale(plan.price()) : Amounts.scale(amount), providerReference, promoCodeId);
        return true;
    }

    private MembershipPlan purchasablePlan(AuthenticatedUser user) {
        if (!user.emailVerified()) {
            throw ApiException.of(ErrorCode.EMAIL_NOT_VERIFIED);
        }
        MembershipPlan plan = plusPlan();
        if (!plan.isForSale()) {
            throw ApiException.of(ErrorCode.PLUS_NOT_AVAILABLE);
        }
        if (!MembershipService.canExtend(membershipService.current(user.userId()))) {
            throw ApiException.of(ErrorCode.ALREADY_PLUS);
        }
        return plan;
    }

    private void grant(UUID userId, MembershipPlan plan, BigDecimal amount, String providerReference, UUID promoCodeId) {
        PlusPeriod period = membershipService.extendPlus(userId, plan.billingDuration(), MembershipSource.SUBSCRIPTION, "PURCHASE");
        purchases.save(MembershipPurchase.record(userId, PlanCode.PLUS, amount, Amounts.CURRENCY, period.startsAt(), period.endsAt(),
                paymentProvider.mode(), providerReference, promoCodeId, clock.instant()));
        if (promoCodeId != null) {
            codes.recordRedemption(promoCodeId, userId);
        }
        audit.user(userId, "PLUS_PURCHASED", Map.of("amount", amount, "endsAt", period.endsAt().toString()));
    }

    private MembershipPlan plusPlan() {
        return plans.findById(PlanCode.PLUS).orElseThrow(ApiException::notFound);
    }
}
