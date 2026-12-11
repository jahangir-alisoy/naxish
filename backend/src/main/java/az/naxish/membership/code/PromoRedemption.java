package az.naxish.membership.code;

import az.naxish.common.domain.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "promo_redemptions")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class PromoRedemption extends AbstractEntity {

    @Column(name = "promo_code_id", nullable = false)
    private UUID promoCodeId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public PromoRedemption(UUID promoCodeId, UUID userId, Instant createdAt) {
        this.promoCodeId = promoCodeId;
        this.userId = userId;
        this.createdAt = createdAt;
    }
}
