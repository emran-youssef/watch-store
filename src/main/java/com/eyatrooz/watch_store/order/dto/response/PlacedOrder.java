package com.eyatrooz.watch_store.order.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.eyatrooz.watch_store.order.entity.Order;
import com.eyatrooz.watch_store.order.enums.CancelledBy;
import com.eyatrooz.watch_store.order.enums.OrderStatus;
import com.eyatrooz.watch_store.order.enums.PaymentMethod;

// Used as the answer when a customer or guest places an order: the same as OrderDetail, plus the cancel window
public record PlacedOrder(
        UUID id, OrderStatus status, PaymentMethod paymentMethod, Instant createdAt,
        List<OrderItemView> items, DeliveryAddress deliveryAddress, String phone,
        CancelledBy cancelledBy, BigDecimal total,
        Instant cancelWindowEndsAt, Instant serverTime
) {

    // cancelWindowEndsAt is the creation time plus the window: created at 12:00:00 with 10 seconds ends at 12:00:10.
    // serverTime is the server's clock now, so the frontend can fix a wrong clock on the customer's device
    public static PlacedOrder from(Order order, int cancelWindowSeconds, Map<Long, String> thumbnails) {
        var items = order.getItems().stream()
                .sorted(Comparator.comparing(orderItem -> orderItem.getId()))
                .map(item -> OrderItemView.from(item, thumbnails.get(item.getProduct().getId())))
                .toList();

        return new PlacedOrder(
                order.getId(), order.getStatus(), order.getPaymentMethod(), order.getCreatedAt(),
                items, DeliveryAddress.from(order), order.getPhone(),
                order.getCancelledBy(), order.getTotal(),
                order.getCreatedAt().plusSeconds(cancelWindowSeconds), Instant.now());
    }
}
