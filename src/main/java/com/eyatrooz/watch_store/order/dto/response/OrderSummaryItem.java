package com.eyatrooz.watch_store.order.dto.response;

import com.eyatrooz.watch_store.order.entity.OrderItem;

// One watch inside an order card on the customer's "my orders" page
public record OrderSummaryItem(
        Long productId, String productName, int quantity, String thumbnailUrl
) {

    public static OrderSummaryItem from(OrderItem item, String thumbnailUrl) {
        return new OrderSummaryItem(
                item.getProduct().getId(), item.getProductNameSnapshot(), item.getQuantity(), thumbnailUrl);
    }
}
