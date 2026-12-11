package az.naxish.membership;

import az.naxish.order.event.OrderFulfilledEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MembershipOrderListener {

    private final MembershipService membership;

    @EventListener
    @Order(2)
    public void onFulfilled(OrderFulfilledEvent event) {
        membership.evaluateEarnedPlus(event.userId());
    }
}
