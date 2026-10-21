package com.eyatrooz.watch_store.order.dto.response;

import com.eyatrooz.watch_store.order.entity.OrderItem;

import java.math.BigDecimal;

// One watch in the owner's order page; name and price are the ones saved in the order
public record AdminOrderItemView(
        Long productId, String productName, int quantity, BigDecimal unitPrice, String thumbnailUrl
) {

    // thumbnailUrl is the product's current first image, or null when it has none
    public static AdminOrderItemView from(OrderItem item, String thumbnailUrl) {
        return new AdminOrderItemView(
                item.getProduct().getId(), item.getProductNameSnapshot(),
                item.getQuantity(), item.getUnitPrice(), thumbnailUrl);
    }
}
