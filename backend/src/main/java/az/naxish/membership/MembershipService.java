package az.naxish.membership;

import az.naxish.audit.AuditService;
import az.naxish.common.money.Amounts;
import az.naxish.pricing.BusinessSettingsService;
import az.naxish.pricing.MembershipSettings;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MembershipService {

    private final MembershipRepository memberships;
    private final MembershipPlanRepository plans;
    private final BusinessSettingsService settings;
    private final AuditService audit;
    private final Clock clock;

    @Transactional(readOnly = true)
    public MembershipStatus current(UUID userId) {
        Instant now = clock.instant();
        return memberships.findById(userId)
                .filter(membership -> membership.isPlusAt(now))
                .map(membership -> new MembershipStatus(PlanCode.PLUS, membership.source(), membership.startsAt(),
                        membership.endsAt(), featuresOf(PlanCode.PLUS)))
                .orElseGet(() -> new MembershipStatus(PlanCode.FREE, MembershipSource.DEFAULT, null, null, featuresOf(PlanCode.FREE)));
    }

    public boolean hasFeature(UUID userId, MembershipFeature feature) {
        return userId != null && current(userId).has(feature);
    }

    @Transactional(readOnly = true)
    public QualifyingSpend qualifyingSpend(UUID userId) {
        MembershipSettings config = settings.membership();
        BigDecimal spent = Amounts.scale(memberships.qualifyingSpendSince(userId,
                clock.instant().minus(Duration.ofDays(config.plusQualifyingWindowDays()))));
        BigDecimal threshold = Amounts.scale(config.plusQualifyingSpendAmount());
        BigDecimal remaining = threshold.subtract(spent).max(BigDecimal.ZERO);
        return new QualifyingSpend(spent, threshold, Amounts.scale(remaining), config.plusQualifyingWindowDays());
    }

    @Transactional
    public void evaluateEarnedPlus(UUID userId) {
        Instant now = clock.instant();
        Membership membership = memberships.findById(userId).orElseGet(() -> Membership.free(userId, now));
        QualifyingSpend spend = qualifyingSpend(userId);
        if (spend.spent().compareTo(spend.threshold()) >= 0) {
            boolean wasPlus = membership.isPlusAt(now);
            Instant endsAt = now.plus(Duration.ofDays(settings.membership().earnedPlusDurationDays()));
            if (wasPlus && membership.endsAt() != null && membership.endsAt().isAfter(endsAt)) {
                return;
            }
            membership.grantPlus(MembershipSource.EARNED, endsAt, null, "QUALIFYING_SPEND", now);
            memberships.save(membership);
            if (!wasPlus) {
                audit.system("PLUS_EARNED", "USER", userId, Map.of("qualifyingSpend", spend.spent()));
            }
        } else if (membership.isNew()) {
            memberships.save(membership);
        }
    }

    @Transactional
    public PlusPeriod extendPlus(UUID userId, Duration duration, MembershipSource source, String reason) {
        Instant now = clock.instant();
        Membership membership = memberships.findById(userId).orElseGet(() -> Membership.free(userId, now));
        boolean running = membership.isPlusAt(now) && membership.endsAt() != null;
        Instant startsAt = running ? membership.endsAt() : now;
        Instant endsAt = startsAt.plus(duration);
        membership.grantPlus(running ? membership.source() : source, endsAt, null, reason, now);
        memberships.save(membership);
        return new PlusPeriod(startsAt, endsAt);
    }

    public static boolean canExtend(MembershipStatus status) {
        return status.plan() == PlanCode.FREE || status.endsAt() != null;
    }

    @Transactional
    public int expireMemberships() {
        Instant now = clock.instant();
        List<Membership> expired = memberships.findExpiredPlus(now);
        int downgraded = 0;
        for (Membership membership : expired) {
            QualifyingSpend spend = qualifyingSpend(membership.userId());
            if (membership.source() == MembershipSource.EARNED && spend.spent().compareTo(spend.threshold()) >= 0) {
                membership.grantPlus(MembershipSource.EARNED, now.plus(Duration.ofDays(settings.membership().earnedPlusDurationDays())),
                        null, "QUALIFYING_SPEND", now);
            } else {
                membership.downgrade("EXPIRED", null, now);
                audit.system("PLUS_EXPIRED", "USER", membership.userId(), Map.of());
                downgraded++;
            }
        }
        return downgraded;
    }

    private Set<MembershipFeature> featuresOf(PlanCode code) {
        return plans.findById(code).map(MembershipPlan::featureSet).orElse(Set.of());
    }
}
