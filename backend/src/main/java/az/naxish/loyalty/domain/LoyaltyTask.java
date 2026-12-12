package az.naxish.loyalty.domain;

import az.naxish.common.domain.AbstractEntity;
import az.naxish.common.i18n.LocalizedText;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "loyalty_tasks")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class LoyaltyTask extends AbstractEntity {

    @Column(nullable = false)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "task_type", nullable = false)
    private TaskType taskType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private LocalizedText title;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private LocalizedText description;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private LocalizedText terms;

    @Column(name = "target_value", nullable = false)
    private int targetValue;

    @Column(name = "reward_points", nullable = false)
    private long rewardPoints;

    @Enumerated(EnumType.STRING)
    @Column(name = "period_type", nullable = false)
    private TaskPeriod periodType;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at")
    private Instant endsAt;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "min_order_amount", nullable = false)
    private BigDecimal minOrderAmount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    public static LoyaltyTask create(String code, TaskType taskType, Instant now) {
        LoyaltyTask task = new LoyaltyTask();
        task.code = code;
        task.taskType = taskType;
        task.createdAt = now;
        return task;
    }

    public void update(LocalizedText title, LocalizedText description, LocalizedText terms, int targetValue, long rewardPoints,
                       TaskPeriod periodType, Instant startsAt, Instant endsAt, boolean active, BigDecimal minOrderAmount, Instant now) {
        this.title = title;
        this.description = description;
        this.terms = terms;
        this.targetValue = targetValue;
        this.rewardPoints = rewardPoints;
        this.periodType = periodType;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.active = active;
        this.minOrderAmount = minOrderAmount;
        this.updatedAt = now;
    }

    public boolean isRunningAt(Instant instant) {
        return active && !instant.isBefore(startsAt) && (endsAt == null || instant.isBefore(endsAt));
    }
}
