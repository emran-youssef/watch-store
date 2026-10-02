package com.eyatrooz.watch_store.product.dto.inventory;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateInventoryRequest(

        @NotNull(message = "Please enter the quantity in stock")
        @Min(value = 0, message = "Quantity can't be negative")
        Integer quantity
) {
}
