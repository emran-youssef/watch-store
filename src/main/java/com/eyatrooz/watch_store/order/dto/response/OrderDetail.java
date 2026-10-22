package com.eyatrooz.watch_store.order.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.eyatrooz.watch_store.order.entity.Order;
import com.eyatrooz.watch_store.order.entity.OrderItem;
import com.eyatrooz.watch_store.order.enums.CancelledBy;
import com.eyatrooz.watch_store.order.enums.OrderStatus;
import com.eyatrooz.watch_store.order.enums.PaymentMethod;

// Used as the answer when a customer or guest opens one order
public record OrderDetail(
        UUID id, OrderStatus status, PaymentMethod paymentMethod, Instant createdAt,
        List<OrderItemView> items, DeliveryAddress deliveryAddress, String phone,
        CancelledBy cancelledBy, BigDecimal total
) {

    // The whole order, with its items sorted by id
    public static OrderDetail from(Order order, Map<Long, String> thumbnails) {
       var items = order.getItems().stream()
               .sorted(Comparator.comparing(orderItem -> orderItem.getId()))
               .map(item -> OrderItemView.from(item, thumbnails.get(item.getProduct().getId())))
               .toList();

        return new OrderDetail(
                order.getId(), order.getStatus(), order.getPaymentMethod(), order.getCreatedAt(),
                items, DeliveryAddress.from(order), order.getPhone(),
                order.getCancelledBy(), order.getTotal());
    }
}
