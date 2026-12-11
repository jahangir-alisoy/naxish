package az.naxish.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.time.ZoneId;
import java.util.List;

@ConfigurationProperties("app")
public record AppProperties(
        boolean demoMode,
        String publicBaseUrl,
        List<String> allowedOrigins,
        ZoneId businessTimeZone,
        String ipHashSecret,
        Session session,
        Otp otp,
        Mail mail,
        Payment payment,
        Storage storage) {

    public AppProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : allowedOrigins.stream().filter(value -> !value.isBlank()).map(String::trim).toList();
    }

    public record Session(String cookieName, boolean cookieSecure, String cookieSameSite, Duration idleTimeout, Duration absoluteTimeout,
                          Duration touchInterval) {
    }

    public record Otp(String pepper, Duration ttl, int maxAttempts, Duration resendCooldown, int maxPerEmailPerHour,
                      int maxPerIpPerHour, int maxVerificationsPerIp, Duration verificationWindow, int lockoutThreshold,
                      Duration lockoutWindow, Duration lockoutDuration) {
    }

    public record Mail(String provider, String from, boolean devMailboxEnabled) {
    }

    public record Payment(String provider, Stripe stripe) {
    }

    public record Stripe(String secretKey, String webhookSecret) {
    }

    public record Storage(String provider, String localDir, long avatarMaxBytes) {
    }
}
