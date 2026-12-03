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
import com.eyatrooz.watch_store.user.entity.Profile;

// Used as the answer when a customer or guest places an order: OrderDetail without userId, plus the cancel window
public record PlacedOrder(
        UUID id, String firstName, String lastName, String email,
        OrderStatus status, PaymentMethod paymentMethod, Instant createdAt,
        List<OrderItemView> items, DeliveryAddress deliveryAddress, String phone,
        CancelledBy cancelledBy, BigDecimal total,
        Instant cancelWindowEndsAt, Instant serverTime
) {

    // cancelWindowEndsAt is the creation time plus the window: created at 12:00:00 with 10 seconds ends at 12:00:10.
    // serverTime is the server's clock now, so the frontend can fix a wrong clock on the customer's device
    public static PlacedOrder from(
            Order order, int cancelWindowSeconds,
            Map<Long, String> thumbnails, Map<Long, Profile> profiles)
    {
        Profile profile = order.getUser() == null ? null : profiles.get(order.getUser().getId());
        String firstName = profile != null ? profile.getFirstName() : order.getGuestFullName();
        String lastName = profile != null ? profile.getLastName() : null;
        String email = order.contactEmail();
        var items = order.getItems().stream()
                .sorted(Comparator.comparing(orderItem -> orderItem.getId()))
                .map(item -> OrderItemView.from(item, thumbnails.get(item.getProduct().getId())))
                .toList();

        return new PlacedOrder(
                order.getId(), firstName, lastName, email,
                order.getStatus(), order.getPaymentMethod(), order.getCreatedAt(),
                items, DeliveryAddress.from(order), order.getPhone(),
                order.getCancelledBy(), order.getTotal(),
                order.getCreatedAt().plusSeconds(cancelWindowSeconds), Instant.now());
    }
}
