package com.eyatrooz.watch_store.cart.dto;

import com.eyatrooz.watch_store.product.dto.product.ProductSummary;

public record CartItemResponse(
        Long id, ProductSummary product, int quantity, boolean available ) {
}
