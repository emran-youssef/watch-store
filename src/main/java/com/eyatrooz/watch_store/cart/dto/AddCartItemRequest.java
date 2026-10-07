package com.eyatrooz.watch_store.cart.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AddCartItemRequest(

        @NotNull(message = "Please choose a product")
        Long productId,

        @NotNull(message = "Please enter the quantity")
        @Min(value = 1, message = "Quantity must be at least 1")
        Integer quantity
) {
}
