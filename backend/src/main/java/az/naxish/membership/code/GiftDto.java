package az.naxish.membership.code;

import java.time.Instant;

public record GiftDto(String code, int days, boolean redeemed, String redeemedBy, Instant redeemedAt, Instant createdAt) {
}
