package com.eyatrooz.watch_store.order.dto.response;

import com.eyatrooz.watch_store.order.entity.Order;
import com.eyatrooz.watch_store.order.entity.OrderItem;
import com.eyatrooz.watch_store.order.enums.CancelledBy;
import com.eyatrooz.watch_store.order.enums.OrderStatus;
import com.eyatrooz.watch_store.order.enums.PaymentMethod;
import com.eyatrooz.watch_store.user.entity.Profile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Used as the answer when the owner opens one order
public record AdminOrderDetail(
        UUID id, Long userId, String firstName, String lastName, String email,
        OrderStatus status, PaymentMethod paymentMethod, Instant createdAt,
        List<AdminOrderItemView> items, DeliveryAddress deliveryAddress, String phone,
        CancelledBy cancelledBy, BigDecimal total
) {

    // The whole order, with its items sorted by id. userId is null for a guest order.
    public static AdminOrderDetail from(Order order, Map<Long, String> thumbnails, Map<Long, Profile> profiles) {
        Profile profile = order.getUser() == null ? null : profiles.get(order.getUser().getId());
        String firstName = profile != null ? profile.getFirstName() : order.getGuestFullName();
        String lastName = profile != null ? profile.getLastName() : null;
        String email = order.contactEmail();
        Long userId = order.getUser() == null ? null : order.getUser().getId();
        var items = order.getItems().stream()
                .sorted(Comparator.comparing(OrderItem::getId))
                .map(item -> AdminOrderItemView.from(item, thumbnails.get(item.getProduct().getId())))
                .toList();

        return new AdminOrderDetail(
                order.getId(), userId, firstName, lastName, email,
                order.getStatus(), order.getPaymentMethod(), order.getCreatedAt(),
                items, DeliveryAddress.from(order), order.getPhone(),
                order.getCancelledBy(), order.getTotal());
    }
}


