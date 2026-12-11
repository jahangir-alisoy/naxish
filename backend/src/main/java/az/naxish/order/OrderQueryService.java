package az.naxish.order;

import az.naxish.common.error.ApiException;
import az.naxish.common.web.PageResponse;
import az.naxish.order.domain.OrderRepository;
import az.naxish.order.dto.OrderDto;
import az.naxish.order.dto.OrderSummaryDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderQueryService {

    private final OrderRepository orders;
    private final OrderViewAssembler views;

    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryDto> list(UUID userId, int page, int size, Locale locale) {
        return PageResponse.of(orders.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size)), order -> views.summary(order, locale));
    }

    @Transactional(readOnly = true)
    public OrderDto get(UUID userId, UUID orderId, Locale locale) {
        return views.toDto(orders.findByIdAndUserId(orderId, userId).orElseThrow(ApiException::notFound), locale);
    }
}
