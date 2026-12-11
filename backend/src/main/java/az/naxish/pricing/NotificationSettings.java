package az.naxish.pricing;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record NotificationSettings(@Min(0) @Max(100) int superDealMinSavingsPercent) {
}
