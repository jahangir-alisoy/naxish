package az.naxish.inbox;

import az.naxish.catalog.domain.Offer;
import az.naxish.catalog.domain.OfferRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final int PAGE = 30;

    private final NotificationRepository notifications;
    private final OfferRepository offers;
    private final EntityManager entityManager;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public InboxDto inbox(UUID userId, Locale locale) {
        List<Notification> rows = notifications.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, PAGE));
        Map<UUID, Offer> offerById = offers.findAllById(rows.stream().map(Notification::offerId).filter(Objects::nonNull).distinct().toList())
                .stream().collect(Collectors.toMap(Offer::getId, Function.identity()));
        List<InboxDto.Item> items = rows.stream()
                .filter(row -> row.offerId() == null || offerById.containsKey(row.offerId()))
                .map(row -> {
                    Offer offer = row.offerId() == null ? null : offerById.get(row.offerId());
                    return new InboxDto.Item(row.getId(), row.kind().name(), row.params(),
                            offer == null ? null : new InboxDto.OfferRef(offer.slug(), offer.title().in(locale), offer.imagePath()),
                            row.readAt() != null, row.createdAt());
                })
                .toList();
        return new InboxDto(notifications.countByUserIdAndReadAtIsNull(userId), items);
    }

    @Transactional
    public void markAllRead(UUID userId) {
        notifications.markAllRead(userId, clock.instant());
    }

    @Transactional
    public void markRead(UUID userId, UUID id) {
        notifications.findByIdAndUserId(id, userId).ifPresent(row -> row.markRead(clock.instant()));
    }

    @Transactional
    public void notify(UUID userId, NotificationKind kind, UUID offerId, Map<String, String> params, String dedupeKey) {
        entityManager.createNativeQuery("""
                        insert into notifications (id, user_id, kind, offer_id, params, dedupe_key, created_at)
                        values (:id, :userId, :kind, :offerId, cast(:params as jsonb), :dedupeKey, :now)
                        on conflict (user_id, dedupe_key) do nothing
                        """)
                .setParameter("id", UUID.randomUUID())
                .setParameter("userId", userId)
                .setParameter("kind", kind.name())
                .setParameter("offerId", offerId)
                .setParameter("params", json(params))
                .setParameter("dedupeKey", dedupeKey)
                .setParameter("now", clock.instant())
                .executeUpdate();
    }

    @Transactional
    public int broadcast(List<UUID> userIds, NotificationKind kind, UUID offerId, Map<String, String> params, String dedupeKey) {
        if (userIds.isEmpty()) {
            return 0;
        }
        Instant now = clock.instant();
        return entityManager.createNativeQuery("""
                        insert into notifications (id, user_id, kind, offer_id, params, dedupe_key, created_at)
                        select gen_random_uuid(), u, :kind, :offerId, cast(:params as jsonb), :dedupeKey, :now
                        from unnest(cast(:userIds as uuid[])) as u
                        on conflict (user_id, dedupe_key) do nothing
                        """)
                .setParameter("kind", kind.name())
                .setParameter("offerId", offerId)
                .setParameter("params", json(params))
                .setParameter("dedupeKey", dedupeKey)
                .setParameter("now", now)
                .setParameter("userIds", userIds.stream().map(UUID::toString).toArray(String[]::new))
                .executeUpdate();
    }

    private String json(Map<String, String> params) {
        return objectMapper.writeValueAsString(params == null ? Map.of() : params);
    }
}
