package az.naxish.loyalty;

import az.naxish.catalog.OfferPricingService;
import az.naxish.common.error.ApiException;
import az.naxish.common.error.ErrorCode;
import az.naxish.loyalty.domain.LedgerEntry;
import az.naxish.loyalty.domain.LedgerEntryType;
import az.naxish.loyalty.domain.LedgerSourceType;
import az.naxish.loyalty.domain.LoyaltyAccount;
import az.naxish.loyalty.domain.LoyaltyAccountRepository;
import az.naxish.loyalty.domain.LoyaltyTier;
import az.naxish.loyalty.domain.LoyaltyTierRepository;
import az.naxish.membership.MembershipFeature;
import az.naxish.membership.MembershipService;
import az.naxish.order.domain.Order;
import az.naxish.order.domain.OrderItem;
import az.naxish.pricing.BusinessSettingsService;
import az.naxish.pricing.LoyaltySettings;
import az.naxish.pricing.PriceCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PointsService {

    private final LedgerService ledger;
    private final LoyaltyAccountRepository accounts;
    private final LoyaltyTierRepository tiers;
    private final MembershipService membership;
    private final BusinessSettingsService settings;
    private final OfferPricingService pricing;

    @Transactional(readOnly = true)
    public long availablePoints(UUID userId) {
        return accounts.findById(userId).map(LoyaltyAccount::availablePoints).orElse(0L);
    }

    @Transactional(readOnly = true)
    public BigDecimal multiplierFor(UUID userId) {
        return accounts.findById(userId)
                .flatMap(account -> tiers.findById(account.tierCode()))
                .map(LoyaltyTier::earnMultiplier)
                .orElse(BigDecimal.ONE);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void redeemForOrder(UUID userId, UUID orderId, String orderNumber, long points) {
        if (points <= 0) {
            return;
        }
        LoyaltyAccount account = ledger.lockAccount(userId);
        if (account.availablePoints() < points) {
            throw ApiException.of(ErrorCode.INSUFFICIENT_POINTS);
        }
        ledger.post(new LedgerService.PostingRequest(userId, LedgerEntryType.REDEEM, -points, redeemKey(orderId),
                LedgerSourceType.ORDER, orderId, null, "ledger.redeem", Map.of("orderNumber", orderNumber)));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void reverseOrderRedemption(UUID orderId) {
        ledger.reverse(redeemKey(orderId), "ledger.redeemReversal");
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void returnRedeemedPointsForItem(Order order, OrderItem item) {
        if (order.pointsRedeemed() <= 0 || order.pointsDiscountAmount().signum() == 0 || item.pointsDiscountAllocated().signum() == 0) {
            return;
        }
        Optional<LedgerEntry> redeem = ledger.find(redeemKey(order.getId()));
        if (redeem.isEmpty()) {
            return;
        }
        long points = BigDecimal.valueOf(order.pointsRedeemed())
                .multiply(item.pointsDiscountAllocated())
                .divide(order.pointsDiscountAmount(), 0, RoundingMode.HALF_UP)
                .longValue();
        ledger.post(new LedgerService.PostingRequest(order.userId(), LedgerEntryType.REVERSAL, points, "REDEEM_RETURN:" + item.getId(),
                LedgerSourceType.ORDER_ITEM, item.getId(), redeem.get().getId(), "ledger.redeemReturn",
                Map.of("orderNumber", order.orderNumber())));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public long awardForOrder(Order order) {
        if (!membership.hasFeature(order.userId(), MembershipFeature.LOYALTY_POINTS)) {
            return 0;
        }
        LoyaltySettings loyalty = settings.loyalty();
        BigDecimal multiplier = multiplierFor(order.userId());
        Map<UUID, Integer> bonuses = pricing.context().campaignBonusByOffer();
        long total = 0;
        for (OrderItem item : order.items()) {
            if (item.isRefunded()) {
                continue;
            }
            long points = PriceCalculator.maxPoints(item.cashPaid(), loyalty.pointsPerAzn(), multiplier)
                    + (long) bonuses.getOrDefault(item.offerId(), 0) * item.quantity();
            Optional<LedgerEntry> posted = ledger.post(new LedgerService.PostingRequest(order.userId(), LedgerEntryType.EARN_PURCHASE,
                    points, earnKey(item.getId()), LedgerSourceType.ORDER_ITEM, item.getId(), null, "ledger.earnPurchase",
                    Map.of("orderNumber", order.orderNumber())));
            if (posted.isPresent()) {
                item.recordPointsEarned(points);
                total += points;
            }
        }
        return total;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void reverseForItem(OrderItem item) {
        ledger.reverse(earnKey(item.getId()), "ledger.earnReversal");
    }

    public static String redeemKey(UUID orderId) {
        return "REDEEM:" + orderId;
    }

    public static String earnKey(UUID orderItemId) {
        return "EARN_PURCHASE:" + orderItemId;
    }
}
