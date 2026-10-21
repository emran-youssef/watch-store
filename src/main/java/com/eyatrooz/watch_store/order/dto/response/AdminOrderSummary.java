package com.eyatrooz.watch_store.order.dto.response;

import com.eyatrooz.watch_store.order.entity.Order;
import com.eyatrooz.watch_store.order.entity.OrderItem;
import com.eyatrooz.watch_store.order.enums.OrderStatus;
import com.eyatrooz.watch_store.order.enums.PaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AdminOrderSummary(
        UUID id, Long userId, String phone, OrderStatus status, PaymentMethod paymentMethod, Instant createdAt,
        int itemCount, BigDecimal total
) {

    // userId is null for a guest order. itemCount is the number of pieces, like in OrderSummary.
    public static AdminOrderSummary from(Order order) {
        Long userId = order.getUser() == null ? null : order.getUser().getId();
        int itemCount = order.getItems().stream().mapToInt(OrderItem::getQuantity).sum();

        return new AdminOrderSummary(
                order.getId(), userId, order.getPhone(), order.getStatus(), order.getPaymentMethod(),
                order.getCreatedAt(), itemCount, order.getTotal());
    }
}
