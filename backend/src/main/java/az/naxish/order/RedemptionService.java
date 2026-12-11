package az.naxish.order;

import az.naxish.order.domain.Order;
import az.naxish.order.domain.Redemption;
import az.naxish.order.domain.RedemptionRepository;
import az.naxish.order.event.OrderCompletedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class RedemptionService {

    private final RedemptionRepository redemptions;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    @Transactional
    public int expireDue() {
        Instant now = clock.instant();
        int expired = 0;
        for (Redemption redemption : redemptions.findDueForExpiry(now)) {
            if (redemption.expireIfDue(now)) {
                expired++;
                Order order = redemption.orderItem().order();
                if (order.completeIfSettled(now)) {
                    events.publishEvent(new OrderCompletedEvent(order.getId(), order.userId(), now));
                }
            }
        }
        return expired;
    }
}
