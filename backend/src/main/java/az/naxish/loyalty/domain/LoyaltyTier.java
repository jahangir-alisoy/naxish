package az.naxish.loyalty.domain;

import az.naxish.common.domain.NewAwareEntity;
import az.naxish.common.i18n.LocalizedText;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "loyalty_tiers")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class LoyaltyTier extends NewAwareEntity<String> {

    @Id
    private String code;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private LocalizedText name;

    @Column(name = "threshold_points", nullable = false)
    private long thresholdPoints;

    @Column(name = "earn_multiplier", nullable = false)
    private BigDecimal earnMultiplier;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private Map<String, List<String>> benefits;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Override
    public String getId() {
        return code;
    }

    public void update(LocalizedText name, long thresholdPoints, BigDecimal earnMultiplier, Map<String, List<String>> benefits) {
        this.name = name;
        this.thresholdPoints = thresholdPoints;
        this.earnMultiplier = earnMultiplier;
        this.benefits = benefits;
    }

    public List<String> benefits(String language) {
        return benefits.getOrDefault("en".equals(language) ? "en" : "az", List.of());
    }
}
