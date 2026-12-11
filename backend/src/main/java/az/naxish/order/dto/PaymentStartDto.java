package az.naxish.order.dto;

public record PaymentStartDto(OrderDto order, String redirectUrl) {
}
