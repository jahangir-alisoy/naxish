package az.naxish.order.dto;

import az.naxish.common.money.MoneyDto;

import java.util.List;
import java.util.UUID;

public record QuoteDto(List<Line> lines, MoneyDto subtotal, long pointsToRedeem, MoneyDto pointsDiscount, MoneyDto total,
                       Long pointsToEarn, PointsOptions points) {

    public record Line(UUID offerId, String title, String imagePath, int quantity, MoneyDto unitPrice, MoneyDto lineTotal) {
    }

    public record PointsOptions(boolean allowed, long available, long maxRedeemable, long maxPartial, String pointValue) {
    }
}
