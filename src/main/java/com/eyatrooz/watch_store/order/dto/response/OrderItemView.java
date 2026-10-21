package com.eyatrooz.watch_store.order.dto.response;

import java.math.BigDecimal;

import com.eyatrooz.watch_store.order.entity.OrderItem;

// The name and price are the ones saved in the order, not the product's current ones.
// Used in the items list of OrderDetail and PlacedOrder
public record OrderItemView(
        Long productId, String productName, int quantity, BigDecimal unitPrice
) {

    public static OrderItemView from(OrderItem item) {
        return new OrderItemView(
                item.getProduct().getId(), item.getProductNameSnapshot(),
                item.getQuantity(), item.getUnitPrice());
    }
}
