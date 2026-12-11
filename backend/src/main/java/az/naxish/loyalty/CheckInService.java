package az.naxish.loyalty;

import az.naxish.common.config.AppProperties;
import az.naxish.common.error.ApiException;
import az.naxish.common.error.ErrorCode;
import az.naxish.loyalty.domain.DailyCheckIn;
import az.naxish.loyalty.domain.DailyCheckInRepository;
import az.naxish.loyalty.domain.LedgerEntryType;
import az.naxish.loyalty.domain.LedgerSourceType;
import az.naxish.loyalty.dto.CheckInDto;
import az.naxish.membership.MembershipFeature;
import az.naxish.membership.MembershipService;
import az.naxish.pricing.BusinessSettingsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CheckInService {

    private final DailyCheckInRepository checkIns;
    private final LedgerService ledger;
    private final MembershipService membership;
    private final BusinessSettingsService settings;
    private final AppProperties properties;
    private final Clock clock;

    @Transactional(readOnly = true)
    public CheckInDto state(UUID userId) {
        return view(userId, today(), null);
    }

    @Transactional
    public CheckInDto checkIn(UUID userId) {
        if (!membership.hasFeature(userId, MembershipFeature.LOYALTY_POINTS)) {
            throw ApiException.of(ErrorCode.PLUS_REQUIRED);
        }
        LocalDate today = today();
        ledger.lockAccount(userId);
        List<DailyCheckIn> recent = checkIns.findByUserIdAndDayGreaterThanEqualOrderByDayAsc(userId, today.minusDays(1));
        if (find(recent, today).isPresent()) {
            return view(userId, today, null);
        }
        int streak = find(recent, today.minusDays(1)).map(previous -> previous.streak() + 1).orElse(1);
        List<Integer> schedule = settings.loyalty().checkInPoints();
        int points = schedule.get((streak - 1) % schedule.size());
        checkIns.save(new DailyCheckIn(userId, today, streak, points, clock.instant()));
        ledger.post(new LedgerService.PostingRequest(userId, LedgerEntryType.EARN_BONUS, points, "CHECK_IN:" + userId + ":" + today,
                LedgerSourceType.CHECK_IN, null, null, "ledger.checkIn", Map.of("day", String.valueOf(streak))));
        return view(userId, today, points);
    }

    @Transactional(readOnly = true)
    public int bestStreak(UUID userId) {
        return checkIns.bestStreak(userId);
    }

    private CheckInDto view(UUID userId, LocalDate today, Integer awarded) {
        List<Integer> schedule = settings.loyalty().checkInPoints();
        List<DailyCheckIn> recent = checkIns.findByUserIdAndDayGreaterThanEqualOrderByDayAsc(userId, today.minusDays(1));
        Optional<DailyCheckIn> current = find(recent, today);
        int streak = current.or(() -> find(recent, today.minusDays(1))).map(DailyCheckIn::streak).orElse(0);
        int position = current.isPresent() ? (streak - 1) % schedule.size() : streak % schedule.size();
        return new CheckInDto(membership.hasFeature(userId, MembershipFeature.LOYALTY_POINTS), current.isPresent(), streak, position,
                schedule, awarded);
    }

    private LocalDate today() {
        return LocalDate.now(clock.withZone(properties.businessTimeZone()));
    }

    private static Optional<DailyCheckIn> find(List<DailyCheckIn> rows, LocalDate day) {
        return rows.stream().filter(row -> row.day().equals(day)).findFirst();
    }
}
