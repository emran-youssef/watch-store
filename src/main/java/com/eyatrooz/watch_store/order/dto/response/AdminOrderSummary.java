package com.eyatrooz.watch_store.order.dto.response;

import com.eyatrooz.watch_store.order.entity.Order;
import com.eyatrooz.watch_store.order.entity.OrderItem;
import com.eyatrooz.watch_store.order.enums.OrderStatus;
import com.eyatrooz.watch_store.order.enums.PaymentMethod;
import com.eyatrooz.watch_store.user.entity.Profile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record AdminOrderSummary(
        UUID id, Long userId, String firstName, String lastName, String email, String phone,
        OrderStatus status, PaymentMethod paymentMethod, Instant createdAt,
        int itemCount, BigDecimal total, List<AdminOrderSummaryItem> items
) {

    // userId is null for a guest order. itemCount is the number of pieces, like in OrderSummary.
    public static AdminOrderSummary from(Order order, Map<Long, String> thumbnails, Map<Long, Profile> profiles) {
        Profile profile = order.getUser() == null ? null : profiles.get(order.getUser().getId());
        String firstName = profile != null ? profile.getFirstName() : order.getGuestFullName();
        String lastName = profile != null ? profile.getLastName() : null;
        String email = order.contactEmail();
        Long userId = order.getUser() == null ? null : order.getUser().getId();
        int itemCount = order.getItems().stream().mapToInt(OrderItem::getQuantity).sum();

        // In the order they were added
        var items = order.getItems().stream()
                .sorted(Comparator.comparing(OrderItem::getId))
                .map(item -> AdminOrderSummaryItem.from(item, thumbnails.get(item.getProduct().getId())))
                .toList();

        return new AdminOrderSummary(
                order.getId(), userId, firstName, lastName, email,
                order.getPhone(), order.getStatus(), order.getPaymentMethod(),
                order.getCreatedAt(), itemCount, order.getTotal(), items);
    }
}
