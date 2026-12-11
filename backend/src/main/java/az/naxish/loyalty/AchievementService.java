package az.naxish.loyalty;

import az.naxish.loyalty.domain.LoyaltyAccount;
import az.naxish.loyalty.domain.LoyaltyAccountRepository;
import az.naxish.loyalty.domain.LoyaltyTier;
import az.naxish.loyalty.domain.LoyaltyTierRepository;
import az.naxish.loyalty.dto.AchievementDto;
import az.naxish.loyalty.task.PurchaseFact;
import az.naxish.loyalty.task.UserFacts;
import az.naxish.loyalty.task.UserFactsLoader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AchievementService {

    private final UserFactsLoader facts;
    private final CheckInService checkIns;
    private final LeagueService leagues;
    private final LoyaltyAccountRepository accounts;
    private final LoyaltyTierRepository tiers;

    @Transactional(readOnly = true)
    public List<AchievementDto> list(UUID userId) {
        UserFacts loaded = facts.load(userId);
        List<PurchaseFact> purchases = loaded.purchases();
        List<LoyaltyTier> ordered = tiers.findAllByOrderByThresholdPointsAsc();
        String tierCode = accounts.findById(userId).map(LoyaltyAccount::tierCode).orElse(ordered.getFirst().code());
        int tierLevel = 1;
        for (int index = 0; index < ordered.size(); index++) {
            if (ordered.get(index).code().equals(tierCode)) {
                tierLevel = index + 1;
            }
        }
        return List.of(
                of("FIRST_ORDER", purchases.stream().map(PurchaseFact::orderId).distinct().count(), 1),
                of("EXPLORER", purchases.stream().map(PurchaseFact::categoryId).filter(Objects::nonNull).distinct().count(), 4),
                of("BUNDLE_FAN", purchases.stream().filter(PurchaseFact::bundle).count(), 3),
                of("CULTURE_REGULAR", loaded.eventAttendances().size(), 5),
                of("PARTNER_HOPPER", purchases.stream().flatMap(purchase -> purchase.partnerIds().stream()).distinct().count(), 5),
                of("STREAK_7", checkIns.bestStreak(userId), 7),
                of("AMBASSADOR", loaded.qualifiedReferrals().size(), 1),
                of("PODIUM", leagues.podiums(userId), 1),
                of("GOLD", tierLevel, ordered.size()));
    }

    private static AchievementDto of(String code, long progress, long target) {
        return new AchievementDto(code, Math.min(progress, target), target, progress >= target);
    }
}
