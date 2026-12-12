package az.naxish.loyalty;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
class LeagueRivals {

    private static final int SLOTS = 3;
    private static final int FIRST_MINUTE = 8 * 60;
    private static final int ACTIVE_MINUTES = 15 * 60 + 30;

    private final EntityManager entityManager;

    record Score(UUID userId, long points, Instant lastAt) {
    }

    Map<UUID, Integer> targets() {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = entityManager.createNativeQuery("select user_id, monthly_target from league_rivals").getResultList();
        return rows.stream().collect(Collectors.toMap(row -> (UUID) row[0], row -> ((Number) row[1]).intValue()));
    }

    List<Score> scores(Map<UUID, Integer> targets, YearMonth season, ZoneId zone, Instant until) {
        return targets.entrySet().stream().map(entry -> simulate(entry.getKey(), entry.getValue(), season, zone, until)).toList();
    }

    static Score simulate(UUID userId, int target, YearMonth season, ZoneId zone, Instant until) {
        long seed = mix(userId.getMostSignificantBits() ^ mix(userId.getLeastSignificantBits()) ^ mix(season.getYear() * 12L + season.getMonthValue()));
        double total = target * (0.8 + 0.4 * unit(seed, 1));
        double activity = 0.28 + 0.4 * unit(seed, 2);
        double weightSum = 0;
        double weightDone = 0;
        Instant lastAt = null;
        for (int day = 1; day <= season.lengthOfMonth(); day++) {
            LocalDate date = season.atDay(day);
            for (int slot = 0; slot < SLOTS; slot++) {
                long key = seed + day * 31L + slot;
                if (unit(key, 3) >= activity) {
                    continue;
                }
                double weight = 0.25 + unit(key, 4) * (0.5 + unit(key, 5) * 1.5);
                int minute = FIRST_MINUTE + (int) (unit(key, 6) * ACTIVE_MINUTES);
                Instant at = date.atStartOfDay(zone).plusMinutes(minute).toInstant();
                weightSum += weight;
                if (at.isBefore(until)) {
                    weightDone += weight;
                    if (lastAt == null || at.isAfter(lastAt)) {
                        lastAt = at;
                    }
                }
            }
        }
        long points = weightSum == 0 ? 0 : Math.round(total * weightDone / weightSum);
        return new Score(userId, points, points == 0 ? null : lastAt);
    }

    private static double unit(long seed, long salt) {
        return (mix(seed * 0x9E3779B97F4A7C15L + salt) >>> 11) * 0x1.0p-53;
    }

    private static long mix(long value) {
        long z = value;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
