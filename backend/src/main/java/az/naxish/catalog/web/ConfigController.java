package az.naxish.catalog.web;

import az.naxish.common.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/config")
@RequiredArgsConstructor
public class ConfigController {

    private final AppProperties properties;

    @GetMapping
    public ClientConfig config() {
        return new ClientConfig(List.of("az", "en"), "az", properties.demoMode(),
                properties.payment().provider().toUpperCase(java.util.Locale.ROOT), "AZN", properties.businessTimeZone().getId());
    }

    public record ClientConfig(List<String> locales, String defaultLocale, boolean demoMode, String paymentMode, String currency,
                               String timeZone) {
    }
}
