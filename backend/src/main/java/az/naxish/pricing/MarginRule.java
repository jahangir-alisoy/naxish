package az.naxish.pricing;

import java.math.BigDecimal;

public record MarginRule(String code, BigDecimal threshold, boolean passed) {
}
