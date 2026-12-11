package az.naxish.loyalty;

import az.naxish.audit.AuditService;
import az.naxish.auth.ReferralRegistrar;
import az.naxish.common.error.ApiException;
import az.naxish.common.error.ErrorCode;
import az.naxish.loyalty.domain.Referral;
import az.naxish.loyalty.domain.ReferralRepository;
import az.naxish.loyalty.domain.ReferralStatus;
import az.naxish.loyalty.task.TaskEngine;
import az.naxish.order.domain.Order;
import az.naxish.pricing.BusinessSettingsService;
import az.naxish.pricing.LoyaltySettings;
import az.naxish.user.domain.User;
import az.naxish.user.domain.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReferralService implements ReferralRegistrar {

    private final ReferralRepository referrals;
    private final UserRepository users;
    private final TaskEngine taskEngine;
    private final BusinessSettingsService settings;
    private final AuditService audit;
    private final az.naxish.common.config.AppProperties properties;
    private final Clock clock;

    @Override
    @Transactional
    public void register(User referee, String referralCode) {
        User referrer = users.findByReferralCode(referralCode)
                .orElseThrow(() -> ApiException.field(ErrorCode.INVALID_REFERRAL_CODE, "referralCode"));
        if (referrer.getId().equals(referee.getId()) || referrer.emailCanonical().equals(referee.emailCanonical())) {
            throw ApiException.field(ErrorCode.INVALID_REFERRAL_CODE, "referralCode");
        }
        if (referrals.existsByRefereeUserId(referee.getId())) {
            return;
        }
        referrals.save(new Referral(referrer.getId(), referee.getId(), referralCode, clock.instant()));
        audit.system("REFERRAL_REGISTERED", "USER", referee.getId(), Map.of("referrerId", referrer.getId()));
    }

    @Transactional
    public void onOrderFulfilled(Order order) {
        Referral referral = referrals.findByRefereeUserId(order.userId()).filter(candidate -> candidate.status() == ReferralStatus.PENDING)
                .orElse(null);
        if (referral == null) {
            return;
        }
        LoyaltySettings.Referral rules = settings.loyalty().referral();
        if (order.totalAmount().compareTo(rules.minFirstOrderAmount()) < 0) {
            return;
        }
        Instant now = clock.instant();
        User referee = users.findById(order.userId()).orElseThrow();
        User referrer = users.findById(referral.referrerUserId()).orElseThrow();
        if (referee.createdAt().plus(Duration.ofDays(rules.maxRefereeAccountAgeDays())).isBefore(now)) {
            referral.reject(null, "ACCOUNT_TOO_OLD", now);
            return;
        }
        Instant monthStart = YearMonth.from(now.atZone(properties.businessTimeZone())).atDay(1)
                .atStartOfDay(properties.businessTimeZone()).toInstant();
        boolean sameNetwork = referee.registrationIpHash() != null && Objects.equals(referee.registrationIpHash(), referrer.registrationIpHash());
        boolean capReached = referrals.countQualifiedSince(referrer.getId(), monthStart) >= rules.maxRewardsPerMonth();
        if (sameNetwork || capReached) {
            referral.reject(order.getId(), sameNetwork ? "SAME_REGISTRATION_NETWORK" : "MONTHLY_CAP_REACHED", now);
            audit.system("REFERRAL_REJECTED", "REFERRAL", referral.getId(), Map.of("reason", referral.note()));
            return;
        }
        referral.qualify(order.getId(), now);
        referrals.flush();
        taskEngine.evaluate(referrer.getId(), now);
    }

    @Transactional
    public void onOrderRefunded(UUID orderId, boolean fullyRefunded) {
        if (!fullyRefunded) {
            return;
        }
        referrals.findByQualifyingOrderId(orderId)
                .filter(referral -> referral.status() == ReferralStatus.QUALIFIED)
                .ifPresent(referral -> {
                    Instant qualifiedAt = referral.qualifiedAt();
                    referral.reverse(clock.instant());
                    referrals.flush();
                    if (qualifiedAt != null) {
                        taskEngine.evaluate(referral.referrerUserId(), qualifiedAt);
                    }
                });
    }

    @Transactional(readOnly = true)
    public List<Referral> forReferrer(UUID referrerId) {
        return referrals.findByReferrerUserIdOrderByCreatedAtDesc(referrerId);
    }
}
