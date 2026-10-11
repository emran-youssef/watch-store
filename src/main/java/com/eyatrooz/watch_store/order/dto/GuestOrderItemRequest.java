package com.eyatrooz.watch_store.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// One product from the cart a guest keeps in the browser
public record GuestOrderItemRequest(

        @NotNull(message = "Please choose a product")
        Long productId,

        @NotNull(message = "Please enter the quantity")
        @Min(value = 1, message = "Quantity must be at least 1")
        Integer quantity
) {
}
