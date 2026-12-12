package az.naxish.pricing;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class BusinessSettingsService {

    private final BusinessSettingRepository repository;
    private final ObjectMapper objectMapper;
    private final Cache<SettingsKey, Object> cache = Caffeine.newBuilder().expireAfterWrite(Duration.ofSeconds(30)).build();

    public PricingSettings pricing() {
        return get(SettingsKey.PRICING, PricingSettings.class);
    }

    public LoyaltySettings loyalty() {
        return get(SettingsKey.LOYALTY, LoyaltySettings.class);
    }

    public MembershipSettings membership() {
        return get(SettingsKey.MEMBERSHIP, MembershipSettings.class);
    }

    public RecommendationSettings recommendation() {
        return get(SettingsKey.RECOMMENDATION, RecommendationSettings.class);
    }

    public NotificationSettings notifications() {
        return get(SettingsKey.NOTIFICATIONS, NotificationSettings.class);
    }

    @SuppressWarnings("unchecked")
    private <T> T get(SettingsKey key, Class<T> type) {
        return (T) cache.get(key, ignored -> repository.findById(key.key())
                .map(setting -> objectMapper.convertValue(setting.value(), type))
                .orElseThrow(() -> new IllegalStateException("Missing business setting " + key.key())));
    }
}
