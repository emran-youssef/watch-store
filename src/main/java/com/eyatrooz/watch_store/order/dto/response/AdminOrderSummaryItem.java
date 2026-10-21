package com.eyatrooz.watch_store.order.dto.response;

import com.eyatrooz.watch_store.order.entity.OrderItem;

// One watch in a row of the owner's order list
public record AdminOrderSummaryItem(
        Long productId, String productName, int quantity, String thumbnailUrl
) {

    // thumbnailUrl is the product's current first image, or null when it has none
    public static AdminOrderSummaryItem from(OrderItem item, String thumbnailUrl) {
        return new AdminOrderSummaryItem(
                item.getProduct().getId(), item.getProductNameSnapshot(), item.getQuantity(), thumbnailUrl);
    }
}
