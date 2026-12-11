package az.naxish.membership;

import az.naxish.audit.AuditService;
import az.naxish.common.error.ApiException;
import az.naxish.common.error.ErrorCode;
import az.naxish.common.money.Amounts;
import az.naxish.common.money.MoneyDto;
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
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlusSubscriptionService {

    private final MembershipRepository memberships;
    private final MembershipPlanRepository plans;
    private final MembershipPurchaseRepository purchases;
    private final MembershipService membershipService;
    private final PaymentProvider paymentProvider;
    private final AuditService audit;
    private final TransactionTemplate transactions;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PlusPlanDto plan(UUID userId) {
        MembershipPlan plan = plusPlan();
        MembershipStatus status = membershipService.current(userId);
        return new PlusPlanDto(MoneyDto.of(plan.price() == null ? BigDecimal.ZERO : plan.price()), plan.billingDuration().toDays(),
                plan.isForSale(), plan.isForSale() && canPurchase(status), status.plan().name(), status.source().name(), status.endsAt());
    }

    public PlusCheckoutDto checkout(AuthenticatedUser user) {
        MembershipPlan plan = purchasablePlan(user);
        BigDecimal price = Amounts.scale(plan.price());
        Optional<String> url = price.signum() == 0 ? Optional.empty() : paymentProvider.hostedCheckoutUrl(new HostedCheckout(
                "Naxış Plus", price, user.email(),
                Map.of(CheckoutMetadata.PURPOSE, CheckoutMetadata.PLUS, CheckoutMetadata.USER_ID, user.userId().toString()),
                "/plus", null));
        if (url.isEmpty()) {
            transactions.executeWithoutResult(status -> grant(user.userId(), purchasablePlan(user), null));
        }
        return new PlusCheckoutDto(plan(user.userId()), url.orElse(null));
    }

    @Transactional
    public boolean completeProviderPurchase(UUID userId, String providerReference) {
        if (purchases.existsByProviderReference(providerReference)) {
            return true;
        }
        MembershipPlan plan = plusPlan();
        if (!plan.isForSale() || !canPurchase(membershipService.current(userId))) {
            return false;
        }
        grant(userId, plan, providerReference);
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
        if (!canPurchase(membershipService.current(user.userId()))) {
            throw ApiException.of(ErrorCode.ALREADY_PLUS);
        }
        return plan;
    }

    private void grant(UUID userId, MembershipPlan plan, String providerReference) {
        Instant now = clock.instant();
        Membership membership = memberships.findById(userId).orElseGet(() -> Membership.free(userId, now));
        Instant periodStart = membership.isPlusAt(now) && membership.endsAt() != null ? membership.endsAt() : now;
        Instant periodEnd = periodStart.plus(plan.billingDuration());
        membership.grantPlus(MembershipSource.SUBSCRIPTION, periodEnd, null, "PURCHASE", now);
        memberships.save(membership);
        BigDecimal amount = Amounts.scale(plan.price());
        purchases.save(MembershipPurchase.record(userId, PlanCode.PLUS, amount, Amounts.CURRENCY, periodStart, periodEnd,
                paymentProvider.mode(), providerReference, now));
        audit.user(userId, "PLUS_PURCHASED", Map.of("amount", amount, "endsAt", periodEnd.toString()));
    }

    private MembershipPlan plusPlan() {
        return plans.findById(PlanCode.PLUS).orElseThrow(ApiException::notFound);
    }

    private static boolean canPurchase(MembershipStatus status) {
        return status.plan() == PlanCode.FREE || status.source() == MembershipSource.SUBSCRIPTION;
    }
}
