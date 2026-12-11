package az.naxish.loyalty.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface DailyCheckInRepository extends JpaRepository<DailyCheckIn, UUID> {

    List<DailyCheckIn> findByUserIdAndDayGreaterThanEqualOrderByDayAsc(UUID userId, LocalDate since);

    @Query("select coalesce(max(c.streak), 0) from DailyCheckIn c where c.userId = :userId")
    int bestStreak(@Param("userId") UUID userId);
}
