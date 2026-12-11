package az.naxish.catalog;

import az.naxish.catalog.domain.Campaign;
import az.naxish.catalog.domain.CampaignRepository;
import az.naxish.catalog.domain.Offer;
import az.naxish.catalog.domain.OfferComponent;
import az.naxish.catalog.domain.PartnerProduct;
import az.naxish.loyalty.domain.LoyaltyTier;
import az.naxish.loyalty.domain.LoyaltyTierRepository;
import az.naxish.pricing.BusinessSettingsService;
import az.naxish.pricing.PriceBreakdown;
import az.naxish.pricing.PriceCalculator;
import az.naxish.pricing.PricingComponent;
import az.naxish.pricing.PricingInput;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OfferPricingService {

    private final PriceCalculator calculator;
    private final BusinessSettingsService settings;
    private final LoyaltyTierRepository tiers;
    private final CampaignRepository campaigns;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PricingContext context() {
        Instant now = clock.instant();
        BigDecimal highest = tiers.findAll().stream().map(LoyaltyTier::earnMultiplier).max(Comparator.naturalOrder()).orElse(BigDecimal.ONE);
        Map<UUID, Integer> bonus = new HashMap<>();
        Map<UUID, CampaignRef> byOffer = new HashMap<>();
        for (Campaign campaign : campaigns.findRunning(now)) {
            CampaignRef ref = new CampaignRef(campaign.getId(), campaign.slug(), campaign.name(), campaign.bannerText(),
                    campaign.audience().name(), campaign.bonusPointsPerUnit(), campaign.endsAt(), campaign.featured());
            campaign.offers().forEach(offer -> {
                bonus.merge(offer.getId(), campaign.bonusPointsPerUnit(), Math::max);
                byOffer.merge(offer.getId(), ref, (left, right) -> left.bonusPointsPerUnit() >= right.bonusPointsPerUnit() ? left : right);
            });
        }
        return new PricingContext(now, settings.pricing(), settings.loyalty(), highest, bonus, byOffer);
    }

    public PriceBreakdown breakdown(Offer offer, PricingContext context) {
        return breakdown(offer.sellingPrice(), offer.components(), context.bonusFor(offer.getId()), context);
    }

    public PriceBreakdown breakdown(BigDecimal sellingPrice, List<OfferComponent> components, int bonusPoints, PricingContext context) {
        List<PricingComponent> inputs = components.stream()
                .map(component -> toInput(component.product(), component.quantity(), component.negotiatedUnitCost()))
                .toList();
        return calculator.calculate(new PricingInput(sellingPrice, inputs, context.pricing(), context.loyalty(),
                context.highestTierMultiplier(), bonusPoints));
    }

    private static PricingComponent toInput(PartnerProduct product, int quantity, BigDecimal negotiatedUnitCost) {
        return new PricingComponent(product.getId(), product.partner().getId(), product.retailPrice(), quantity, product.costModel(),
                product.unitNetCost(), product.commissionPercent(), negotiatedUnitCost);
    }
}
