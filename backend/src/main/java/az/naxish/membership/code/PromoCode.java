package az.naxish.membership.code;

import az.naxish.common.domain.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "promo_codes")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class PromoCode extends AbstractEntity {

    @Column(nullable = false)
    private String code;

    @Column(name = "code_key", nullable = false)
    private String codeKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PromoKind kind;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PromoSource source;

    @Column(name = "percent_off")
    private Integer percentOff;

    @Column(name = "plus_days")
    private Integer plusDays;

    @Column(name = "owner_user_id")
    private UUID ownerUserId;

    @Column(name = "owner_reward_points", nullable = false)
    private int ownerRewardPoints;

    @Column(name = "max_redemptions")
    private Integer maxRedemptions;

    @Column(name = "redemption_count", nullable = false)
    private int redemptionCount;

    @Column(name = "starts_at")
    private Instant startsAt;

    @Column(name = "ends_at")
    private Instant endsAt;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "paid_amount")
    private BigDecimal paidAmount;

    @Column(name = "provider_reference")
    private String providerReference;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    public static PromoCode gift(String code, UUID purchaserId, int days, BigDecimal paidAmount, String providerReference, Instant now) {
        PromoCode gift = new PromoCode();
        gift.code = code;
        gift.codeKey = PromoCodes.key(code);
        gift.kind = PromoKind.PLUS_DAYS;
        gift.source = PromoSource.GIFT;
        gift.plusDays = days;
        gift.ownerUserId = purchaserId;
        gift.maxRedemptions = 1;
        gift.active = true;
        gift.paidAmount = paidAmount;
        gift.providerReference = providerReference;
        gift.createdAt = now;
        gift.updatedAt = now;
        return gift;
    }

    public boolean isUsableAt(Instant now) {
        return active && (startsAt == null || !now.isBefore(startsAt)) && (endsAt == null || now.isBefore(endsAt));
    }

    public boolean isExhausted() {
        return maxRedemptions != null && redemptionCount >= maxRedemptions;
    }

    public void redeemed(Instant now) {
        redemptionCount++;
        updatedAt = now;
    }
}
