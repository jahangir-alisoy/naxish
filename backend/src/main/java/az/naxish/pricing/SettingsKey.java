package az.naxish.pricing;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SettingsKey {
    PRICING("pricing", PricingSettings.class),
    LOYALTY("loyalty", LoyaltySettings.class),
    MEMBERSHIP("membership", MembershipSettings.class),
    RECOMMENDATION("recommendation", RecommendationSettings.class),
    NOTIFICATIONS("notifications", NotificationSettings.class);

    private final String key;
    private final Class<?> type;
}
