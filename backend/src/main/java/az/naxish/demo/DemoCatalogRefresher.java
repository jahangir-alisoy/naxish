package az.naxish.demo;

import az.naxish.catalog.OfferCatalog;
import az.naxish.catalog.domain.CampaignRepository;
import az.naxish.catalog.domain.Offer;
import az.naxish.catalog.domain.OfferRepository;
import az.naxish.catalog.domain.PartnerProductRepository;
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

@Component
@ConditionalOnProperty(name = "app.demo-mode", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class DemoCatalogRefresher {

    private static final Duration STALE_AFTER = Duration.ofDays(14);
    private static final Duration TARGET_AGE = Duration.ofDays(3);

    private final PartnerProductRepository products;
    private final OfferRepository offers;
    private final CampaignRepository campaigns;
    private final OfferCatalog catalog;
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
            return;
        }
        Duration shift = Duration.ofDays(Duration.between(oldestStart, now.minus(TARGET_AGE)).toDays());
        products.findAll().stream().filter(product -> product.partner().demo()).forEach(product -> product.shiftDates(shift, now));
        demoOffers.forEach(offer -> offer.shiftSaleWindow(shift, now));
        campaigns.findAll().stream().filter(campaign -> campaign.offers().stream().anyMatch(demoOffers::contains))
                .forEach(campaign -> campaign.shift(shift, now));
        catalog.evict();
        log.info("Demo catalog dates moved forward by {} days", shift.toDays());
    }
}
