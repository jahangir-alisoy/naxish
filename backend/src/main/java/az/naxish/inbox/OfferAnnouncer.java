package az.naxish.inbox;

import az.naxish.catalog.OfferCatalog;
import az.naxish.catalog.OfferSnapshot;
import az.naxish.common.config.AppProperties;
import az.naxish.common.money.MoneyDto;
import az.naxish.notification.EmailSender;
import az.naxish.notification.EmailTemplateRenderer;
import az.naxish.pricing.BusinessSettingsService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OfferAnnouncer {

    private static final int MAX_EMAILS = 500;

    private final OfferCatalog catalog;
    private final NotificationService notifications;
    private final EmailSender emails;
    private final EmailTemplateRenderer templates;
    private final BusinessSettingsService settings;
    private final AppProperties properties;
    private final EntityManager entityManager;
    private final TransactionTemplate transactions;
    private final Clock clock;

    public void announce() {
        Instant now = clock.instant();
        Map<UUID, OfferSnapshot> live = catalog.onSale().stream()
                .filter(snapshot -> snapshot.sellable() && snapshot.available() > 0)
                .collect(Collectors.toMap(OfferSnapshot::id, Function.identity()));
        List<Pending> pending = transactions.execute(status -> pending());
        if (pending == null) {
            return;
        }
        for (Pending offer : pending) {
            OfferSnapshot snapshot = live.get(offer.id());
            if (snapshot == null) {
                continue;
            }
            boolean superDeal = snapshot.pricing().savingsPercent()
                    .compareTo(BigDecimal.valueOf(settings.notifications().superDealMinSavingsPercent())) >= 0;
            if (offer.plusAnnouncedAt() == null) {
                announceToPlus(snapshot, offer.saleStartsAt(), superDeal, now);
            }
            if (offer.publicAnnouncedAt() == null && (snapshot.plusOnly() || !snapshot.earlyAccessAt(now))) {
                announceToEveryone(snapshot, offer.saleStartsAt(), superDeal && !snapshot.plusOnly(), now);
            }
        }
    }

    private void announceToPlus(OfferSnapshot snapshot, Instant saleStartsAt, boolean superDeal, Instant now) {
        NotificationKind kind = snapshot.plusOnly() ? NotificationKind.EXCLUSIVE : snapshot.earlyAccessAt(now) ? NotificationKind.EARLY_ACCESS : null;
        List<Recipient> recipients = kind == null ? List.of() : recipients(true, snapshot.id(), saleStartsAt, now);
        transactions.executeWithoutResult(status -> {
            if (kind != null) {
                notifications.broadcast(recipients.stream().map(Recipient::userId).toList(), kind, snapshot.id(), params(snapshot),
                        kind + ":" + snapshot.id() + ":" + saleStartsAt.getEpochSecond());
            }
            mark(snapshot.id(), "plus_announced_at", now);
        });
        if (superDeal && kind != null) {
            email(snapshot, recipients, true);
        }
    }

    private void announceToEveryone(OfferSnapshot snapshot, Instant saleStartsAt, boolean superDeal, Instant now) {
        List<Recipient> recipients = superDeal ? recipients(false, snapshot.id(), saleStartsAt, now) : List.of();
        transactions.executeWithoutResult(status -> {
            if (superDeal) {
                notifications.broadcast(recipients.stream().map(Recipient::userId).toList(), NotificationKind.SUPER_DEAL, snapshot.id(),
                        params(snapshot), NotificationKind.SUPER_DEAL + ":" + snapshot.id() + ":" + saleStartsAt.getEpochSecond());
            }
            mark(snapshot.id(), "public_announced_at", now);
        });
        if (superDeal) {
            email(snapshot, recipients, false);
        }
    }

    private void email(OfferSnapshot snapshot, List<Recipient> recipients, boolean early) {
        String base = properties.publicBaseUrl() == null ? "" : properties.publicBaseUrl().replaceAll("/+$", "");
        int sent = 0;
        for (Recipient recipient : recipients) {
            if (!recipient.dealEmails() || sent >= MAX_EMAILS) {
                continue;
            }
            Locale locale = Locale.forLanguageTag(recipient.locale());
            emails.send(templates.dealEmail(recipient.email(), snapshot.title().in(locale), MoneyDto.of(snapshot.sellingPrice()),
                    MoneyDto.of(snapshot.pricing().referenceRetail()), snapshot.pricing().savingsPercent().stripTrailingZeros().toPlainString(),
                    base + "/offers/" + snapshot.slug(), base + "/account/settings", early, locale));
            sent++;
        }
        if (sent > 0) {
            log.info("Sent {} deal emails for offer {}", sent, snapshot.slug());
        }
    }

    private static Map<String, String> params(OfferSnapshot snapshot) {
        return Map.of("percent", snapshot.pricing().savingsPercent().setScale(0, RoundingMode.HALF_UP).toPlainString(),
                "price", snapshot.sellingPrice().toPlainString());
    }

    private List<Pending> pending() {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = entityManager.createNativeQuery("""
                        select id, sale_starts_at, plus_announced_at, public_announced_at from offers
                        where status = 'PUBLISHED' and (plus_announced_at is null or public_announced_at is null)
                        """)
                .getResultList();
        return rows.stream().map(row -> new Pending((UUID) row[0], instant(row[1]), instant(row[2]), instant(row[3]))).toList();
    }

    private List<Recipient> recipients(boolean plus, UUID offerId, Instant saleStartsAt, Instant now) {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = entityManager.createNativeQuery("""
                        select u.id, u.email, coalesce(p.locale, 'az'), coalesce(p.deal_emails, true)
                        from users u
                        left join user_preferences p on p.user_id = u.id
                        left join memberships m on m.user_id = u.id and m.plan_code = 'PLUS' and (m.ends_at is null or m.ends_at > :now)
                        where u.status = 'ACTIVE' and (m.user_id is not null) = :plus
                          and not exists (select 1 from notifications n where n.user_id = u.id and n.offer_id = :offerId and n.created_at >= :saleStartsAt)
                        """)
                .setParameter("now", now)
                .setParameter("plus", plus)
                .setParameter("offerId", offerId)
                .setParameter("saleStartsAt", saleStartsAt)
                .getResultList();
        return rows.stream().map(row -> new Recipient((UUID) row[0], (String) row[1], (String) row[2], (Boolean) row[3])).toList();
    }

    private void mark(UUID offerId, String column, Instant now) {
        entityManager.createNativeQuery("update offers set " + column + " = :now where id = :id")
                .setParameter("now", now)
                .setParameter("id", offerId)
                .executeUpdate();
    }

    private static Instant instant(Object value) {
        return switch (value) {
            case null -> null;
            case Instant instant -> instant;
            case OffsetDateTime offset -> offset.toInstant();
            case Timestamp timestamp -> timestamp.toInstant();
            default -> throw new IllegalStateException("Unexpected timestamp " + value.getClass());
        };
    }

    private record Pending(UUID id, Instant saleStartsAt, Instant plusAnnouncedAt, Instant publicAnnouncedAt) {
    }

    private record Recipient(UUID userId, String email, String locale, boolean dealEmails) {
    }
}
