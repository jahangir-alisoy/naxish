package az.naxish.catalog;

import az.naxish.favorite.Favorite;
import az.naxish.favorite.FavoriteRepository;
import az.naxish.loyalty.domain.LoyaltyAccountRepository;
import az.naxish.loyalty.domain.LoyaltyTier;
import az.naxish.loyalty.domain.LoyaltyTierRepository;
import az.naxish.membership.MembershipService;
import az.naxish.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ViewerResolver {

    private final MembershipService membership;
    private final FavoriteRepository favorites;
    private final LoyaltyAccountRepository accounts;
    private final LoyaltyTierRepository tiers;

    @Transactional(readOnly = true)
    public Viewer resolve(AuthenticatedUser principal) {
        if (principal == null) {
            return new Viewer(null, null, BigDecimal.ONE, Set.of(), LocaleContextHolder.getLocale());
        }
        BigDecimal multiplier = accounts.findById(principal.userId())
                .flatMap(account -> tiers.findById(account.tierCode()))
                .map(LoyaltyTier::earnMultiplier)
                .orElse(BigDecimal.ONE);
        Set<UUID> favoriteIds = favorites.findByUser(principal.userId()).stream()
                .map(Favorite::offerId)
                .collect(Collectors.toSet());
        return new Viewer(principal.userId(), membership.current(principal.userId()), multiplier, favoriteIds, LocaleContextHolder.getLocale());
    }
}
