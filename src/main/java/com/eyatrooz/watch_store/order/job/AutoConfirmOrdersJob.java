package com.eyatrooz.watch_store.order.job;

import com.eyatrooz.watch_store.cart.repository.CartItemRepository;
import com.eyatrooz.watch_store.order.entity.Order;
import com.eyatrooz.watch_store.order.enums.OrderStatus;
import com.eyatrooz.watch_store.order.event.OrderEmailEvent;
import com.eyatrooz.watch_store.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class AutoConfirmOrdersJob {

    private final OrderRepository orderRepository;
    private final CartItemRepository cartItemRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${app.order.cancel-window-seconds}")
    private int cancelWindowSeconds;

    @Transactional
    @Scheduled(fixedDelayString = "${app.order.auto-confirm-seconds}", timeUnit = TimeUnit.SECONDS)
    public void autoConfirmOrders(){
        // With a 10 seconds window at 12:00:30, every PENDING order created before 12:00:20 is confirmed
        var createdBefore = Instant.now().minusSeconds(cancelWindowSeconds);
        var orders = orderRepository.findOrdersToAutoConfirm(createdBefore);

        int confirmed = 0;
        for (Order order : orders) {
            // Saved to the database when the transaction ends
            order.confirm();
            confirmed++;

            // A guest order has no user, and a guest has no cart on the backend
            if (order.getUser() != null)
                cartItemRepository.removeOrderedProducts(order.getUser().getId(), order.getId());

            // The "order placed" email goes out only after all the confirms are saved
            eventPublisher.publishEvent(new OrderEmailEvent(order.contactEmail(), order.getId(), OrderStatus.CONFIRMED, order.isGuest()));
        }

        if (confirmed > 0)
            log.info("------ Orders auto-confirmed: count={} ------", confirmed);
    }
}
