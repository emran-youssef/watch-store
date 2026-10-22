package com.eyatrooz.watch_store.order.dto.response;

import java.math.BigDecimal;

import com.eyatrooz.watch_store.order.entity.OrderItem;

// One watch on the order page, and in the answer right after placing an order
public record OrderItemView(
        Long productId, String productName, int quantity, BigDecimal unitPrice, String thumbnailUrl
) {

    // thumbnailUrl is the product's current first image, or null when it has none
    public static OrderItemView from(OrderItem item, String thumbnailUrl) {
        return new OrderItemView(
                item.getProduct().getId(), item.getProductNameSnapshot(),
                item.getQuantity(), item.getUnitPrice(), thumbnailUrl);
    }
}
