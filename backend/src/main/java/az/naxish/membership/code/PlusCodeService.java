package az.naxish.membership.code;

import az.naxish.audit.AuditService;
import az.naxish.common.error.ApiException;
import az.naxish.common.error.ErrorCode;
import az.naxish.common.error.RateLimitedException;
import az.naxish.common.money.Amounts;
import az.naxish.common.money.MoneyDto;
import az.naxish.inbox.NotificationKind;
import az.naxish.inbox.NotificationService;
import az.naxish.loyalty.LedgerService;
import az.naxish.loyalty.domain.LedgerEntryType;
import az.naxish.loyalty.domain.LedgerSourceType;
import az.naxish.membership.MembershipPlan;
import az.naxish.membership.MembershipPlanRepository;
import az.naxish.membership.MembershipService;
import az.naxish.membership.MembershipSource;
import az.naxish.membership.PlanCode;
import az.naxish.membership.PlusPeriod;
import az.naxish.payment.CheckoutMetadata;
import az.naxish.payment.HostedCheckout;
import az.naxish.payment.PaymentProvider;
import az.naxish.security.AuthenticatedUser;
import az.naxish.security.RateLimitDecision;
import az.naxish.security.RateLimiter;
import az.naxish.user.domain.User;
import az.naxish.user.domain.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlusCodeService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final PromoCodeRepository codes;
    private final PromoRedemptionRepository redemptions;
    private final MembershipPlanRepository plans;
    private final MembershipService membership;
    private final UserRepository users;
    private final LedgerService ledger;
    private final NotificationService notifications;
    private final PaymentProvider paymentProvider;
    private final RateLimiter rateLimiter;
    private final AuditService audit;
    private final TransactionTemplate transactions;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PromoPreviewDto preview(AuthenticatedUser user, String code) {
        limit(user.userId());
        PromoCode promo = usable(code, user.userId());
        if (!MembershipService.canExtend(membership.current(user.userId()))) {
            throw ApiException.of(ErrorCode.ALREADY_PLUS);
        }
        MembershipPlan plan = plan();
        BigDecimal price = Amounts.scale(plan.price() == null ? BigDecimal.ZERO : plan.price());
        if (promo.kind() == PromoKind.DISCOUNT && !plan.isForSale()) {
            throw ApiException.of(ErrorCode.PLUS_NOT_AVAILABLE);
        }
        BigDecimal finalPrice = promo.kind() == PromoKind.DISCOUNT ? discounted(price, promo) : Amounts.zero();
        return new PromoPreviewDto(promo.code(), promo.kind().name(), promo.percentOff(), promo.plusDays(), MoneyDto.of(price),
                MoneyDto.of(finalPrice), from(promo));
    }

    @Transactional
    public PlusPeriod redeem(AuthenticatedUser user, String code) {
        if (!user.emailVerified()) {
            throw ApiException.of(ErrorCode.EMAIL_NOT_VERIFIED);
        }
        limit(user.userId());
        PromoCode promo = codes.findForUpdate(usable(code, user.userId()).getId()).orElseThrow(ApiException::notFound);
        check(promo, user.userId());
        if (promo.kind() != PromoKind.PLUS_DAYS) {
            throw ApiException.field(ErrorCode.PROMO_CODE_INVALID, "code");
        }
        if (!MembershipService.canExtend(membership.current(user.userId()))) {
            throw ApiException.of(ErrorCode.ALREADY_PLUS);
        }
        PlusPeriod period = membership.extendPlus(user.userId(), Duration.ofDays(promo.plusDays()), MembershipSource.GIFT, "CODE");
        record(promo, user.userId());
        audit.user(user.userId(), "PLUS_CODE_REDEEMED", Map.of("code", promo.code(), "endsAt", period.endsAt().toString()));
        return period;
    }

    @Transactional(readOnly = true)
    public PromoCode discountFor(UUID userId, String code) {
        PromoCode promo = usable(code, userId);
        if (promo.kind() != PromoKind.DISCOUNT) {
            throw ApiException.field(ErrorCode.PROMO_CODE_INVALID, "code");
        }
        return promo;
    }

    @Transactional
    public void recordRedemption(UUID promoCodeId, UUID userId) {
        codes.findForUpdate(promoCodeId)
                .filter(promo -> !redemptions.existsByPromoCodeIdAndUserId(promo.getId(), userId))
                .ifPresent(promo -> record(promo, userId));
    }

    public GiftCheckoutDto giftCheckout(AuthenticatedUser user) {
        if (!user.emailVerified()) {
            throw ApiException.of(ErrorCode.EMAIL_NOT_VERIFIED);
        }
        MembershipPlan plan = plan();
        if (!plan.isForSale()) {
            throw ApiException.of(ErrorCode.PLUS_NOT_AVAILABLE);
        }
        BigDecimal price = Amounts.scale(plan.price());
        Optional<String> url = paymentProvider.hostedCheckoutUrl(new HostedCheckout("Naxış Plus Gift", price, user.email(),
                Map.of(CheckoutMetadata.PURPOSE, CheckoutMetadata.GIFT, CheckoutMetadata.USER_ID, user.userId().toString()),
                "/plus?gift=1", null));
        if (url.isPresent()) {
            return new GiftCheckoutDto(url.get(), null);
        }
        GiftDto gift = transactions.execute(status -> toDto(createGift(user.userId(), plan, price, null), null, null));
        return new GiftCheckoutDto(null, gift);
    }

    @Transactional
    public boolean completeGiftPurchase(UUID userId, String providerReference, BigDecimal amount) {
        if (codes.findByProviderReference(providerReference).isPresent()) {
            return true;
        }
        MembershipPlan plan = plan();
        createGift(userId, plan, amount == null ? Amounts.scale(plan.price()) : Amounts.scale(amount), providerReference);
        return true;
    }

    @Transactional(readOnly = true)
    public List<GiftDto> gifts(UUID userId) {
        List<PromoCode> owned = codes.findByOwnerUserIdAndSourceOrderByCreatedAtDesc(userId, PromoSource.GIFT);
        Map<UUID, PromoRedemption> byCode = redemptions.findByPromoCodeIdIn(owned.stream().map(PromoCode::getId).toList()).stream()
                .collect(Collectors.toMap(PromoRedemption::promoCodeId, Function.identity(), (left, right) -> left));
        Map<UUID, User> redeemers = users.findAllById(byCode.values().stream().map(PromoRedemption::userId).toList()).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        return owned.stream().map(promo -> {
            PromoRedemption redemption = byCode.get(promo.getId());
            User redeemer = redemption == null ? null : redeemers.get(redemption.userId());
            return toDto(promo, redemption, redeemer);
        }).toList();
    }

    public static BigDecimal discounted(BigDecimal price, PromoCode promo) {
        BigDecimal factor = HUNDRED.subtract(BigDecimal.valueOf(promo.percentOff()));
        return price.multiply(factor).divide(HUNDRED, 2, RoundingMode.HALF_UP).max(BigDecimal.ZERO);
    }

    private PromoCode createGift(UUID userId, MembershipPlan plan, BigDecimal amount, String providerReference) {
        String code = PromoCodes.newGiftCode();
        while (codes.existsByCodeKey(PromoCodes.key(code))) {
            code = PromoCodes.newGiftCode();
        }
        PromoCode gift = codes.save(PromoCode.gift(code, userId, (int) plan.billingDuration().toDays(), amount, providerReference,
                clock.instant()));
        audit.user(userId, "PLUS_GIFT_PURCHASED", Map.of("amount", amount));
        return gift;
    }

    private void record(PromoCode promo, UUID userId) {
        Instant now = clock.instant();
        redemptions.save(new PromoRedemption(promo.getId(), userId, now));
        promo.redeemed(now);
        if (promo.source() == PromoSource.GIFT && promo.ownerUserId() != null && !promo.ownerUserId().equals(userId)) {
            String name = users.findById(userId).map(User::shortName).orElse("");
            notifications.notify(promo.ownerUserId(), NotificationKind.GIFT_REDEEMED, null, Map.of("name", name == null ? "" : name),
                    "GIFT:" + promo.getId());
        }
        if (promo.ownerRewardPoints() > 0 && promo.ownerUserId() != null && !promo.ownerUserId().equals(userId)) {
            ledger.post(new LedgerService.PostingRequest(promo.ownerUserId(), LedgerEntryType.EARN_BONUS, promo.ownerRewardPoints(),
                    "PROMO:" + promo.getId() + ":" + userId, LedgerSourceType.PROMO, promo.getId(), null, "ledger.promoReward",
                    Map.of("code", promo.code())));
        }
    }

    private PromoCode usable(String code, UUID userId) {
        PromoCode promo = codes.findByCodeKey(PromoCodes.key(code))
                .filter(candidate -> candidate.isUsableAt(clock.instant()))
                .orElseThrow(() -> ApiException.field(ErrorCode.PROMO_CODE_INVALID, "code"));
        check(promo, userId);
        return promo;
    }

    private void check(PromoCode promo, UUID userId) {
        if (promo.source() == PromoSource.PERSON && userId.equals(promo.ownerUserId())) {
            throw ApiException.field(ErrorCode.PROMO_CODE_INVALID, "code");
        }
        if (promo.isExhausted() || redemptions.existsByPromoCodeIdAndUserId(promo.getId(), userId)) {
            throw ApiException.field(ErrorCode.PROMO_CODE_USED, "code");
        }
    }

    private String from(PromoCode promo) {
        if (promo.ownerUserId() == null || (promo.source() != PromoSource.GIFT && promo.source() != PromoSource.PERSON)) {
            return null;
        }
        return users.findById(promo.ownerUserId()).map(User::shortName).orElse(null);
    }

    private void limit(UUID userId) {
        RateLimitDecision decision = rateLimiter.tryAcquire("promo-code:" + userId, 20, Duration.ofHours(1));
        if (!decision.allowed()) {
            throw new RateLimitedException(ErrorCode.RATE_LIMITED, decision.retryAfter());
        }
    }

    private MembershipPlan plan() {
        return plans.findById(PlanCode.PLUS).orElseThrow(ApiException::notFound);
    }

    private static GiftDto toDto(PromoCode promo, PromoRedemption redemption, User redeemer) {
        return new GiftDto(promo.code(), promo.plusDays(), redemption != null, redeemer == null ? null : redeemer.shortName(),
                redemption == null ? null : redemption.createdAt(), promo.createdAt());
    }
}
