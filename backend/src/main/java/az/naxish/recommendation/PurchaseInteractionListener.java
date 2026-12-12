package az.naxish.recommendation;

import az.naxish.order.domain.OrderRepository;
import az.naxish.order.event.OrderFulfilledEvent;
import az.naxish.recommendation.domain.InteractionType;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PurchaseInteractionListener {

    private final OrderRepository orders;
    private final InteractionService interactions;

    @EventListener
    @Order(3)
    public void onFulfilled(OrderFulfilledEvent event) {
        orders.findById(event.orderId()).ifPresent(order -> order.items().forEach(item ->
                interactions.record(order.userId(), InteractionType.PURCHASE, item.offerId(), item.categoryId(), null,
                        item.recommendationRequestId(), null)));
    }
}
