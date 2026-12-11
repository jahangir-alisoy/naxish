package az.naxish.membership;

import az.naxish.common.domain.NewAwareEntity;
import az.naxish.common.i18n.LocalizedText;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "membership_plans")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class MembershipPlan extends NewAwareEntity<PlanCode> {

    @Id
    @Enumerated(EnumType.STRING)
    private PlanCode code;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private LocalizedText name;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private LocalizedText description;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private List<String> features;

    private BigDecimal price;

    @Column(name = "billing_period")
    private String billingPeriod;

    @Column(nullable = false)
    private boolean purchasable;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Override
    public PlanCode getId() {
        return code;
    }

    public Set<MembershipFeature> featureSet() {
        return features.stream().map(MembershipFeature::valueOf).collect(Collectors.toUnmodifiableSet());
    }

    public boolean isForSale() {
        return purchasable && price != null && price.signum() > 0;
    }

    public Duration billingDuration() {
        return "YEAR".equals(billingPeriod) ? Duration.ofDays(365) : Duration.ofDays(30);
    }
}
