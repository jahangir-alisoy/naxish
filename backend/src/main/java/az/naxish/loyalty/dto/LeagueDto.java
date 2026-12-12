package az.naxish.loyalty.dto;

import java.time.Instant;
import java.util.List;

public record LeagueDto(boolean available, String season, Instant endsAt, String tier, String tierName, Integer myRank, long myScore,
                        Long nextGap, Long podiumGap, List<Integer> prizes, int players, List<Entry> entries) {

    public record Entry(int rank, String name, String initials, long score, boolean me) {
    }
}
