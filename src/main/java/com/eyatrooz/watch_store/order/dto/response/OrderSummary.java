package com.eyatrooz.watch_store.order.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.eyatrooz.watch_store.order.entity.Order;
import com.eyatrooz.watch_store.order.entity.OrderItem;
import com.eyatrooz.watch_store.order.enums.OrderStatus;
import com.eyatrooz.watch_store.order.enums.PaymentMethod;

// Used as one order in the "my orders" list
public record OrderSummary(
        UUID id, OrderStatus status, PaymentMethod paymentMethod, Instant createdAt,
        int itemCount, BigDecimal total, List<OrderSummaryItem> items
) {

    // itemCount is the number of pieces: 2 of one watch and 1 of another is 3
    public static OrderSummary from(Order order, Map<Long, String> thumbnails) {
        int itemCount = order.getItems().stream().mapToInt(OrderItem::getQuantity).sum();

        // In the order they were added
        var items = order.getItems().stream()
                .sorted(Comparator.comparing(OrderItem::getId))
                .map(item -> OrderSummaryItem.from(item, thumbnails.get(item.getProduct().getId())))
                .toList();

        return new OrderSummary(
                order.getId(), order.getStatus(), order.getPaymentMethod(), order.getCreatedAt(),
                itemCount, order.getTotal(), items);
    }
}
