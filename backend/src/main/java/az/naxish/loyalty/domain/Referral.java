package az.naxish.loyalty.domain;

import az.naxish.common.domain.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "referrals")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Referral extends AbstractEntity {

    @Column(name = "referrer_user_id", nullable = false)
    private UUID referrerUserId;

    @Column(name = "referee_user_id", nullable = false)
    private UUID refereeUserId;

    @Column(name = "code_used", nullable = false)
    private String codeUsed;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReferralStatus status;

    @Column(name = "qualifying_order_id")
    private UUID qualifyingOrderId;

    @Column(name = "qualified_at")
    private Instant qualifiedAt;

    @Column(name = "note")
    private String note;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Referral(UUID referrerUserId, UUID refereeUserId, String codeUsed, Instant now) {
        this.referrerUserId = referrerUserId;
        this.refereeUserId = refereeUserId;
        this.codeUsed = codeUsed;
        this.status = ReferralStatus.PENDING;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void qualify(UUID orderId, Instant now) {
        this.status = ReferralStatus.QUALIFIED;
        this.qualifyingOrderId = orderId;
        this.qualifiedAt = now;
        this.updatedAt = now;
    }

    public void reject(UUID orderId, String note, Instant now) {
        this.status = ReferralStatus.REJECTED;
        this.qualifyingOrderId = orderId;
        this.note = note;
        this.updatedAt = now;
    }

    public void reverse(Instant now) {
        this.status = ReferralStatus.REVERSED;
        this.updatedAt = now;
    }
}
