package az.naxish.loyalty.dto;

import java.time.Instant;
import java.util.List;

public record ReferralInfoDto(String code, String shareUrl, long rewardPoints, int joined, int qualified, long earnedPoints,
                              List<Entry> referrals) {

    public record Entry(String name, String status, Instant createdAt, Instant qualifiedAt) {
    }
}
