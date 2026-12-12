package az.naxish.loyalty;

import az.naxish.common.config.AppProperties;
import az.naxish.inbox.NotificationKind;
import az.naxish.inbox.NotificationService;
import az.naxish.loyalty.domain.LedgerEntryType;
import az.naxish.loyalty.domain.LedgerSourceType;
import az.naxish.loyalty.domain.LoyaltyAccount;
import az.naxish.loyalty.domain.LoyaltyAccountRepository;
import az.naxish.loyalty.domain.LoyaltyTier;
import az.naxish.loyalty.domain.LoyaltyTierRepository;
import az.naxish.loyalty.dto.LeagueDto;
import az.naxish.membership.MembershipFeature;
import az.naxish.membership.MembershipService;
import az.naxish.pricing.BusinessSettingsService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LeagueService {

    private static final int TOP = 10;
    private static final UUID NOBODY = new UUID(0, 0);
    private static final String EARN_TYPES = "('EARN_PURCHASE', 'EARN_TASK', 'EARN_BONUS')";

    private final EntityManager entityManager;
    private final LoyaltyAccountRepository accounts;
    private final LoyaltyTierRepository tiers;
    private final LedgerService ledger;
    private final LeagueRivals rivals;
    private final NotificationService notifications;
    private final MembershipService membership;
    private final BusinessSettingsService settings;
    private final AppProperties properties;
    private final Clock clock;

    @Transactional(readOnly = true)
    public LeagueDto standings(UUID userId, Locale locale) {
        ZoneId zone = properties.businessTimeZone();
        YearMonth season = YearMonth.now(clock.withZone(zone));
        List<LoyaltyTier> ordered = tiers.findAllByOrderByThresholdPointsAsc();
        String tierCode = accounts.findById(userId).map(LoyaltyAccount::tierCode).orElse(ordered.getFirst().code());
        LoyaltyTier tier = ordered.stream().filter(candidate -> candidate.code().equals(tierCode)).findFirst().orElse(ordered.getFirst());
        List<Integer> prizes = settings.loyalty().leaguePrizes();
        List<Row> rows = rows(season, tier.code(), userId, TOP, rivals.targets());
        Row mine = rows.stream().filter(row -> row.userId().equals(userId)).findFirst().orElse(null);
        int players = rows.isEmpty() ? 0 : rows.getFirst().players();
        List<LeagueDto.Entry> entries = rows.stream()
                .filter(row -> row.rank() <= TOP || row.userId().equals(userId))
                .map(row -> new LeagueDto.Entry(row.rank(), row.name(), row.initials(), row.score(), row.userId().equals(userId)))
                .toList();
        Long nextGap = mine == null ? null : gap(rows, mine, mine.rank() - 1);
        Long podiumGap = mine == null || mine.rank() <= prizes.size() ? null : gap(rows, mine, prizes.size());
        return new LeagueDto(membership.hasFeature(userId, MembershipFeature.LOYALTY_POINTS), season.toString(),
                season.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant(), tier.code(), tier.name().in(locale),
                mine == null ? null : mine.rank(), mine == null ? 0 : mine.score(), nextGap, podiumGap, prizes, players, entries);
    }

    private static Long gap(List<Row> rows, Row mine, int rank) {
        return rows.stream().filter(row -> row.rank() == rank).findFirst().map(row -> row.score() - mine.score() + 1).orElse(null);
    }

    @Transactional
    public int payoutPreviousSeason() {
        YearMonth season = YearMonth.now(clock.withZone(properties.businessTimeZone())).minusMonths(1);
        List<Integer> prizes = settings.loyalty().leaguePrizes();
        Map<UUID, Integer> targets = rivals.targets();
        int paid = 0;
        for (LoyaltyTier tier : tiers.findAllByOrderByThresholdPointsAsc()) {
            if (alreadyPaid(season, tier.code())) {
                continue;
            }
            for (Row row : rows(season, tier.code(), null, prizes.size(), targets)) {
                if (row.score() <= 0 || row.rank() > prizes.size() || targets.containsKey(row.userId())) {
                    continue;
                }
                int points = prizes.get(row.rank() - 1);
                Map<String, String> params = Map.of("rank", String.valueOf(row.rank()), "tier", tier.code(), "season", season.toString());
                if (points > 0 && ledger.post(new LedgerService.PostingRequest(row.userId(), LedgerEntryType.EARN_BONUS, points,
                        "LEAGUE:" + season + ":" + tier.code() + ":" + row.rank(), LedgerSourceType.LEAGUE, null, null, "ledger.leaguePrize",
                        params)).isPresent()) {
                    Map<String, String> notice = new HashMap<>(params);
                    notice.put("points", String.valueOf(points));
                    notifications.notify(row.userId(), NotificationKind.LEAGUE_PRIZE, null, notice, "LEAGUE:" + season + ":" + tier.code());
                    paid++;
                }
            }
        }
        if (paid > 0) {
            log.info("Paid {} league prizes for {}", paid, season);
        }
        return paid;
    }

    @Transactional(readOnly = true)
    public long podiums(UUID userId) {
        return ((Number) entityManager.createNativeQuery(
                        "select count(*) from loyalty_ledger_entries where user_id = :userId and source_type = 'LEAGUE' and entry_type = 'EARN_BONUS'")
                .setParameter("userId", userId)
                .getSingleResult()).longValue();
    }

    private boolean alreadyPaid(YearMonth season, String tier) {
        return ((Number) entityManager.createNativeQuery(
                        "select count(*) from loyalty_ledger_entries where source_type = 'LEAGUE' and idempotency_key like :prefix")
                .setParameter("prefix", "LEAGUE:" + season + ":" + tier + ":%")
                .getSingleResult()).longValue() > 0;
    }

    private List<Row> rows(YearMonth season, String tier, UUID me, int top, Map<UUID, Integer> targets) {
        ZoneId zone = properties.businessTimeZone();
        Instant start = season.atDay(1).atStartOfDay(zone).toInstant();
        Instant end = season.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant();
        Instant now = clock.instant();
        Map<UUID, Integer> others = new HashMap<>(targets);
        if (me != null) {
            others.remove(me);
        }
        List<LeagueRivals.Score> simulated = rivals.scores(others, season, zone, now.isBefore(end) ? now : end);
        @SuppressWarnings("unchecked")
        List<Object[]> result = entityManager.createNativeQuery("""
                        with rivals as (
                            select v.user_id, v.score, case when v.last_ms > 0 then to_timestamp(v.last_ms / 1000.0) end as last_at
                            from unnest(cast(string_to_array(:rivalIds, ',') as uuid[]), cast(string_to_array(:rivalScores, ',') as bigint[]),
                                        cast(string_to_array(:rivalTimes, ',') as bigint[])) as v(user_id, score, last_ms)
                        ), earned as (
                            select e.user_id, sum(e.points) as score, max(e.created_at) as last_at
                            from loyalty_ledger_entries e
                            left join loyalty_ledger_entries r on r.id = e.reverses_entry_id
                            where e.created_at >= :start and e.created_at < :end and e.source_type <> 'LEAGUE'
                              and (e.entry_type in %1$s or (e.entry_type = 'REVERSAL' and r.entry_type in %1$s))
                              and e.user_id not in (select user_id from rivals)
                            group by e.user_id
                        ), scores as (
                            select user_id, score, last_at, false as rival from earned
                            union all
                            select user_id, score, last_at, true from rivals
                        ), ranked as (
                            select a.user_id, coalesce(s.score, 0) as score,
                                   row_number() over (order by coalesce(s.score, 0) desc, s.last_at asc nulls last, a.user_id) as rank,
                                   count(*) over () as players
                            from loyalty_accounts a
                            join users u on u.id = a.user_id
                            left join scores s on s.user_id = a.user_id
                            where a.tier_code = :tier and u.status = 'ACTIVE'
                              and (coalesce(s.score, 0) > 0 or coalesce(s.rival, false) or a.user_id = cast(:me as uuid))
                        )
                        select r.user_id, u.first_name, u.last_name, u.username, r.score, r.rank, r.players
                        from ranked r join users u on u.id = r.user_id
                        where r.rank <= :top or r.user_id = cast(:me as uuid)
                           or r.rank = (select mine.rank - 1 from ranked mine where mine.user_id = cast(:me as uuid))
                        order by r.rank
                        """.formatted(EARN_TYPES))
                .setParameter("rivalIds", join(simulated, score -> score.userId().toString()))
                .setParameter("rivalScores", join(simulated, score -> String.valueOf(score.points())))
                .setParameter("rivalTimes", join(simulated, score -> String.valueOf(score.lastAt() == null ? 0 : score.lastAt().toEpochMilli())))
                .setParameter("start", start)
                .setParameter("end", end)
                .setParameter("tier", tier)
                .setParameter("me", (me == null ? NOBODY : me).toString())
                .setParameter("top", top)
                .getResultList();
        return result.stream().map(Row::of).toList();
    }

    private static String join(List<LeagueRivals.Score> scores, Function<LeagueRivals.Score, String> value) {
        return scores.stream().map(value).collect(Collectors.joining(","));
    }

    private record Row(UUID userId, String name, String initials, long score, int rank, int players) {

        static Row of(Object[] values) {
            String first = (String) values[1];
            String last = (String) values[2];
            String username = (String) values[3];
            String name;
            String initials;
            if (first != null && !first.isBlank()) {
                String surname = last == null || last.isBlank() ? "" : " " + last.strip().charAt(0) + ".";
                name = first.strip() + surname;
                initials = (first.strip().substring(0, 1) + (last == null || last.isBlank() ? "" : last.strip().substring(0, 1)))
                        .toUpperCase(Locale.ROOT);
            } else if (username != null && !username.isBlank()) {
                name = username;
                initials = username.substring(0, 1).toUpperCase(Locale.ROOT);
            } else {
                name = "Naxış";
                initials = "N";
            }
            return new Row((UUID) values[0], name, initials, ((Number) values[4]).longValue(), ((Number) values[5]).intValue(),
                    ((Number) values[6]).intValue());
        }
    }
}
