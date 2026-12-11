package az.naxish.membership.code;

import az.naxish.common.money.MoneyDto;

public record PromoPreviewDto(String code, String kind, Integer percentOff, Integer days, MoneyDto price, MoneyDto finalPrice, String from) {
}
