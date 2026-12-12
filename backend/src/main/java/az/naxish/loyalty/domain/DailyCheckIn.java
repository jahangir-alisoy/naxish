package az.naxish.loyalty.domain;

import az.naxish.common.domain.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "daily_check_ins")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class DailyCheckIn extends AbstractEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private LocalDate day;

    @Column(nullable = false)
    private int streak;

    @Column(nullable = false)
    private int points;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public DailyCheckIn(UUID userId, LocalDate day, int streak, int points, Instant createdAt) {
        this.userId = userId;
        this.day = day;
        this.streak = streak;
        this.points = points;
        this.createdAt = createdAt;
    }
}
