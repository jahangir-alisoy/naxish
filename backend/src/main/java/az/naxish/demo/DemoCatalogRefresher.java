package az.naxish.demo;

import az.naxish.catalog.OfferCatalog;
import az.naxish.catalog.domain.CampaignRepository;
import az.naxish.catalog.domain.Offer;
import az.naxish.catalog.domain.OfferRepository;
import az.naxish.catalog.domain.OfferVisibility;
import az.naxish.catalog.domain.PartnerProductRepository;
import az.naxish.pricing.BusinessSettingsService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "app.demo-mode", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class DemoCatalogRefresher {

    private static final Duration STALE_AFTER = Duration.ofDays(14);
    private static final Duration TARGET_AGE = Duration.ofDays(3);
    private static final Map<String, Duration> EARLY_ACCESS_AGES = Map.of("imax-premiere", Duration.ofMinutes(25),
            "planetarium-show", Duration.ofHours(5), "pottery-workshop", Duration.ofHours(17));

    private final PartnerProductRepository products;
    private final OfferRepository offers;
    private final CampaignRepository campaigns;
    private final OfferCatalog catalog;
    private final BusinessSettingsService settings;
    private final EntityManager entityManager;
    private final Clock clock;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void onStartup() {
        refresh();
    }

    @Transactional
    public void refresh() {
        Instant now = clock.instant();
        List<Offer> demoOffers = offers.findAll().stream()
                .filter(offer -> !offer.components().isEmpty()
                        && offer.components().stream().allMatch(component -> component.product().partner().demo()))
                .toList();
        Instant oldestStart = demoOffers.stream().map(Offer::saleStartsAt).min(Comparator.naturalOrder()).orElse(now);
        if (!oldestStart.isBefore(now.minus(STALE_AFTER))) {
            armEarlyAccess(demoOffers, now);
            return;
        }
        Duration shift = Duration.ofDays(Duration.between(oldestStart, now.minus(TARGET_AGE)).toDays());
        products.findAll().stream().filter(product -> product.partner().demo()).forEach(product -> product.shiftDates(shift, now));
        demoOffers.forEach(offer -> offer.shiftSaleWindow(shift, now));
        campaigns.findAll().stream().filter(campaign -> campaign.offers().stream().anyMatch(demoOffers::contains))
                .forEach(campaign -> campaign.shift(shift, now));
        armEarlyAccess(demoOffers, now);
        catalog.evict();
        log.info("Demo catalog dates moved forward by {} days", shift.toDays());
    }

    private void armEarlyAccess(List<Offer> demoOffers, Instant now) {
        int hours = settings.membership().earlyAccessHours();
        if (hours <= 0) {
            return;
        }
        Duration window = Duration.ofHours(hours);
        boolean changed = false;
        for (Offer offer : demoOffers) {
            Duration age = EARLY_ACCESS_AGES.get(offer.slug());
            if (age == null || offer.visibility() != OfferVisibility.PUBLIC
                    || !offer.saleEndsAt().isAfter(now.plus(window))) {
                continue;
            }
            Instant until = offer.saleStartsAt().plus(window);
            if (!offer.saleStartsAt().isAfter(now) && until.isAfter(now.plus(window.dividedBy(2)))) {
                continue;
            }
            offer.restartSale(now.minus(age), now);
            entityManager.createNativeQuery("update offers set plus_announced_at = null, public_announced_at = null where id = :id")
                    .setParameter("id", offer.getId())
                    .executeUpdate();
            changed = true;
        }
        if (changed) {
            catalog.evict();
        }
    }
}
