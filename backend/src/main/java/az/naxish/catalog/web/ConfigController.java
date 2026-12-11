package az.naxish.catalog.web;

import az.naxish.common.config.AppProperties;
import az.naxish.common.money.MoneyDto;
import az.naxish.membership.MembershipPlan;
import az.naxish.membership.MembershipPlanRepository;
import az.naxish.membership.PlanCode;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/config")
@RequiredArgsConstructor
public class ConfigController {

    private final AppProperties properties;
    private final MembershipPlanRepository plans;

    @GetMapping
    @Transactional(readOnly = true)
    public ClientConfig config() {
        PlusOffer plus = plans.findById(PlanCode.PLUS).map(ConfigController::offer).orElse(null);
        return new ClientConfig(List.of("az", "en"), "az", properties.demoMode(), "AZN", properties.businessTimeZone().getId(), plus);
    }

    private static PlusOffer offer(MembershipPlan plan) {
        return new PlusOffer(MoneyDto.of(plan.price() == null ? BigDecimal.ZERO : plan.price()), plan.billingDuration().toDays(),
                plan.isForSale());
    }

    public record ClientConfig(List<String> locales, String defaultLocale, boolean demoMode, String currency, String timeZone,
                               PlusOffer plus) {
    }

    public record PlusOffer(MoneyDto price, long periodDays, boolean forSale) {
    }
}
