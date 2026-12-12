package az.naxish.loyalty.web;

import az.naxish.common.web.PageResponse;
import az.naxish.loyalty.AchievementService;
import az.naxish.loyalty.CheckInService;
import az.naxish.loyalty.LeagueService;
import az.naxish.loyalty.LoyaltyQueryService;
import az.naxish.loyalty.dto.AchievementDto;
import az.naxish.loyalty.dto.CheckInDto;
import az.naxish.loyalty.dto.LeagueDto;
import az.naxish.loyalty.dto.LedgerEntryDto;
import az.naxish.loyalty.dto.LoyaltySummaryDto;
import az.naxish.loyalty.dto.ReferralInfoDto;
import az.naxish.loyalty.dto.TaskDto;
import az.naxish.security.AuthenticatedUser;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Validated
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
public class LoyaltyController {

    private final LoyaltyQueryService loyalty;
    private final CheckInService checkIns;
    private final LeagueService leagues;
    private final AchievementService achievements;

    @GetMapping({"/loyalty", "/membership"})
    public LoyaltySummaryDto summary(@AuthenticationPrincipal AuthenticatedUser user) {
        return loyalty.summary(user.userId(), LocaleContextHolder.getLocale());
    }

    @GetMapping("/loyalty/ledger")
    public PageResponse<LedgerEntryDto> ledger(@AuthenticationPrincipal AuthenticatedUser user,
                                               @RequestParam(defaultValue = "0") @Min(0) int page,
                                               @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return loyalty.ledger(user.userId(), page, size);
    }

    @GetMapping("/loyalty/tasks")
    public List<TaskDto> tasks(@AuthenticationPrincipal AuthenticatedUser user) {
        return loyalty.tasks(user.userId(), LocaleContextHolder.getLocale());
    }

    @GetMapping("/check-in")
    public CheckInDto checkInState(@AuthenticationPrincipal AuthenticatedUser user) {
        return checkIns.state(user.userId());
    }

    @PostMapping("/check-in")
    public CheckInDto checkIn(@AuthenticationPrincipal AuthenticatedUser user) {
        return checkIns.checkIn(user.userId());
    }

    @GetMapping("/league")
    public LeagueDto league(@AuthenticationPrincipal AuthenticatedUser user) {
        return leagues.standings(user.userId(), LocaleContextHolder.getLocale());
    }

    @GetMapping("/achievements")
    public List<AchievementDto> achievements(@AuthenticationPrincipal AuthenticatedUser user) {
        return achievements.list(user.userId());
    }

    @GetMapping("/referral")
    public ReferralInfoDto referral(@AuthenticationPrincipal AuthenticatedUser user) {
        return loyalty.referral(user.userId());
    }
}
