package az.naxish.order.web;

import az.naxish.common.web.PageResponse;
import az.naxish.order.OrderLifecycleService;
import az.naxish.order.OrderPaymentService;
import az.naxish.order.OrderQueryService;
import az.naxish.order.RefundService;
import az.naxish.order.dto.OrderDto;
import az.naxish.order.dto.OrderSummaryDto;
import az.naxish.order.dto.PaymentStartDto;
import az.naxish.order.dto.RefundRequest;
import az.naxish.security.AuthenticatedUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@Validated
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderQueryService queries;
    private final OrderLifecycleService lifecycle;
    private final OrderPaymentService payments;
    private final RefundService refunds;

    @GetMapping
    public PageResponse<OrderSummaryDto> list(@AuthenticationPrincipal AuthenticatedUser user,
                                              @RequestParam(defaultValue = "0") @Min(0) int page,
                                              @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return queries.list(user.userId(), page, size, LocaleContextHolder.getLocale());
    }

    @GetMapping("/{orderId}")
    public OrderDto get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID orderId) {
        return queries.get(user.userId(), orderId, LocaleContextHolder.getLocale());
    }

    @PostMapping("/{orderId}/payment")
    public PaymentStartDto pay(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID orderId) {
        return payments.start(user, orderId, LocaleContextHolder.getLocale());
    }

    @PostMapping("/{orderId}/cancel")
    public OrderDto cancel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID orderId) {
        return lifecycle.cancelByCustomer(user.userId(), orderId, LocaleContextHolder.getLocale());
    }

    @PostMapping("/{orderId}/refund")
    public OrderDto refund(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID orderId, @Valid @RequestBody RefundRequest request) {
        return refunds.refundByCustomer(user.userId(), orderId, request.orderItemIds(), request.reason(), LocaleContextHolder.getLocale());
    }
}
