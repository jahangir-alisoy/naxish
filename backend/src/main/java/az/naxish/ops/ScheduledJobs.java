package az.naxish.ops;

import az.naxish.auth.OtpService;
import az.naxish.auth.SessionService;
import az.naxish.demo.DemoCatalogRefresher;
import az.naxish.inbox.OfferAnnouncer;
import az.naxish.loyalty.LeagueService;
import az.naxish.membership.MembershipService;
import az.naxish.order.OrderLifecycleService;
import az.naxish.order.RedemptionService;
import az.naxish.pricing.BusinessSettingsService;
import az.naxish.recommendation.InteractionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.jobs.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class ScheduledJobs {

    private final OrderLifecycleService orders;
    private final RedemptionService redemptions;
    private final MembershipService membership;
    private final SessionService sessions;
    private final OtpService otp;
    private final InteractionService interactions;
    private final BusinessSettingsService settings;
    private final LeagueService leagues;
    private final OfferAnnouncer announcer;
    private final ObjectProvider<DemoCatalogRefresher> demoRefresher;

    @Scheduled(fixedDelayString = "PT1M", initialDelayString = "PT30S")
    public void expirePendingOrders() {
        int expired;
        do {
            expired = orders.expireDuePending(50);
            if (expired > 0) {
                log.info("Expired {} pending orders", expired);
            }
        } while (expired == 50);
    }

    @Scheduled(fixedDelayString = "PT5M", initialDelayString = "PT20S")
    public void announceOffers() {
        announcer.announce();
    }

    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT2M")
    public void expireRedemptions() {
        int expired = redemptions.expireDue();
        if (expired > 0) {
            log.info("Expired {} vouchers", expired);
        }
    }

    @Scheduled(cron = "0 0 3 * * *", zone = "Asia/Baku")
    public void dailyMaintenance() {
        log.info("Daily maintenance: memberships downgraded={}, sessions purged={}, otp purged={}, interactions purged={}",
                membership.expireMemberships(), sessions.purgeExpired(), otp.purgeOld(),
                interactions.purgeExpired(settings.recommendation().eventRetentionDays()));
        leagues.payoutPreviousSeason();
        demoRefresher.ifAvailable(DemoCatalogRefresher::refresh);
    }
}
