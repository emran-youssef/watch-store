package com.eyatrooz.watch_store.order.job;

import com.eyatrooz.watch_store.cart.repository.CartItemRepository;
import com.eyatrooz.watch_store.order.entity.Order;
import com.eyatrooz.watch_store.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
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
            // 0 means the customer confirmed the order first, so its cart is already done
            if (orderRepository.confirmIfPending(order.getId()) == 0)
                continue;

            confirmed++;

            // A guest order has no user, and a guest has no cart on the backend
            if (order.getUser() != null)
                cartItemRepository.removeOrderedProducts(order.getUser().getId(), order.getId());
        }

        if (confirmed > 0)
            log.info("------ Orders auto-confirmed: count={} ------", confirmed);
    }
}
