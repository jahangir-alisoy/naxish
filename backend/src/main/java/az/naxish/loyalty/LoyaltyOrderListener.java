package az.naxish.loyalty;

import az.naxish.loyalty.task.TaskEngine;
import az.naxish.order.domain.OrderRepository;
import az.naxish.order.event.OrderCompletedEvent;
import az.naxish.order.event.OrderFulfilledEvent;
import az.naxish.order.event.OrderRefundedEvent;
import az.naxish.pricing.AwardTrigger;
import az.naxish.pricing.BusinessSettingsService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LoyaltyOrderListener {

    private final OrderRepository orders;
    private final PointsService points;
    private final ReferralService referrals;
    private final TaskEngine taskEngine;
    private final BusinessSettingsService settings;

    @EventListener
    @Order(1)
    public void onFulfilled(OrderFulfilledEvent event) {
        az.naxish.order.domain.Order order = orders.findById(event.orderId()).orElseThrow();
        if (settings.loyalty().awardTrigger() == AwardTrigger.FULFILLED) {
            points.awardForOrder(order);
            taskEngine.evaluate(event.userId(), event.fulfilledAt());
        }
        referrals.onOrderFulfilled(order);
    }

    @EventListener
    @Order(1)
    public void onCompleted(OrderCompletedEvent event) {
        if (settings.loyalty().awardTrigger() == AwardTrigger.COMPLETED) {
            points.awardForOrder(orders.findById(event.orderId()).orElseThrow());
            taskEngine.evaluate(event.userId(), event.completedAt());
        }
    }

    @EventListener
    @Order(1)
    public void onRefunded(OrderRefundedEvent event) {
        referrals.onOrderRefunded(event.orderId(), event.fullyRefunded());
        if (event.fulfilledAt() != null) {
            taskEngine.evaluate(event.userId(), event.fulfilledAt());
        }
    }
}
