package az.naxish.assistant;

import az.naxish.common.error.ErrorCode;
import az.naxish.common.error.RateLimitedException;
import az.naxish.security.AuthenticatedUser;
import az.naxish.security.RateLimitDecision;
import az.naxish.security.RateLimiter;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AssistantService {

    private static final double ANSWER_THRESHOLD = 0.45;
    private static final double RELATED_THRESHOLD = 0.25;
    private static final List<String> STARTERS = List.of("plus", "points-use", "early", "league", "gift", "refund");

    private final FaqEntryRepository entries;
    private final FaqMatcher matcher;
    private final RateLimiter rateLimiter;
    private final EntityManager entityManager;
    private final Clock clock;
    private final Cache<String, List<FaqEntry>> cache = Caffeine.newBuilder().expireAfterWrite(Duration.ofMinutes(5)).build();

    @Transactional
    public AssistantReplyDto ask(AuthenticatedUser user, String question, String ip, Locale locale) {
        RateLimitDecision decision = rateLimiter.tryAcquire("assistant:" + (user == null ? ip : user.userId()), 30, Duration.ofMinutes(10));
        if (!decision.allowed()) {
            throw new RateLimitedException(ErrorCode.RATE_LIMITED, decision.retryAfter());
        }
        String language = "en".equals(locale.getLanguage()) ? "en" : "az";
        List<FaqMatcher.Match> ranked = matcher.rank(question, active());
        FaqMatcher.Match best = ranked.isEmpty() ? null : ranked.getFirst();
        if (best != null && best.score() >= ANSWER_THRESHOLD) {
            List<String> related = ranked.stream().skip(1).filter(match -> match.score() >= RELATED_THRESHOLD).limit(3)
                    .map(match -> match.entry().question(language)).filter(Objects::nonNull).toList();
            return new AssistantReplyDto(true, best.entry().answer().in(locale), best.entry().link(), best.entry().question(language),
                    (int) Math.round(Math.min(1, best.score()) * 100), related, null, false);
        }
        List<String> related = ranked.stream().filter(match -> match.score() >= RELATED_THRESHOLD).limit(3)
                .map(match -> match.entry().question(language)).filter(Objects::nonNull).toList();
        boolean worthTicket = FaqMatcher.normalize(question).length() >= 8;
        if (user == null || !worthTicket) {
            return new AssistantReplyDto(false, null, null, null, 0, related, null, user == null && worthTicket);
        }
        return new AssistantReplyDto(false, null, null, null, 0, related, createTicket(user, question.strip(), language), false);
    }

    public List<String> suggestions(Locale locale) {
        String language = "en".equals(locale.getLanguage()) ? "en" : "az";
        List<FaqEntry> all = active();
        return STARTERS.stream()
                .map(code -> all.stream().filter(entry -> entry.code().equals(code)).findFirst().map(entry -> entry.question(language)).orElse(null))
                .filter(Objects::nonNull)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TicketDto> tickets(UUID userId) {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = entityManager.createNativeQuery(
                        "select ticket_number, question, status, created_at from support_tickets where user_id = :userId order by created_at desc limit 20")
                .setParameter("userId", userId)
                .getResultList();
        return rows.stream().map(row -> new TicketDto(((Number) row[0]).longValue(), (String) row[1], (String) row[2], instant(row[3]))).toList();
    }

    private long createTicket(AuthenticatedUser user, String question, String language) {
        Object number = entityManager.createNativeQuery("""
                        insert into support_tickets (id, user_id, email, question, locale, created_at)
                        values (:id, :userId, :email, :question, :locale, :now)
                        returning ticket_number
                        """)
                .setParameter("id", UUID.randomUUID())
                .setParameter("userId", user.userId())
                .setParameter("email", user.email())
                .setParameter("question", question.length() > 1000 ? question.substring(0, 1000) : question)
                .setParameter("locale", language)
                .setParameter("now", clock.instant())
                .getSingleResult();
        return ((Number) number).longValue();
    }

    private List<FaqEntry> active() {
        return cache.get("all", ignored -> List.copyOf(entries.findByActiveTrueOrderBySortOrderAsc()));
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
}
