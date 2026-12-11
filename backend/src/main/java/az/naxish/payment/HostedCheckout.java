package az.naxish.payment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public record HostedCheckout(String productName, BigDecimal amount, String customerEmail, Map<String, String> metadata,
                             String returnPath, Instant expiresAt) {
}
