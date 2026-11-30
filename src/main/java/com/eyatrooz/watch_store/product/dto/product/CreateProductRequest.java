package com.eyatrooz.watch_store.product.dto.product;

import com.eyatrooz.watch_store.product.enums.Gender;
import com.eyatrooz.watch_store.product.enums.Movement;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateProductRequest(

        @NotBlank(message = "Please enter the product name")
        @Size(max = 255, message = "Name must be at most 255 characters")
        String name,

        @NotBlank(message = "Please enter the brand")
        @Size(max = 100, message = "Brand must be at most 100 characters")
        String brand,

        @NotNull(message = "Please enter the price")
        @DecimalMin(value = "0.00", message = "Price can't be negative")
        @Digits(integer = 8, fraction = 2, message = "Price can have at most 8 digits and 2 decimals")
        BigDecimal price,

        @NotNull(message = "Please choose the gender")
        Gender gender,

        @NotNull(message = "Please choose the movement")
        Movement movement,

        @NotBlank(message = "Please enter the color")
        @Size(max = 50, message = "Color must be at most 50 characters")
        String color,

        @NotNull(message = "Please enter the case size")
        @DecimalMin(value = "0.1", message = "Case size must be greater than 0")
        @Digits(integer = 3, fraction = 1, message = "Case size can have at most 3 digits and 1 decimal")
        BigDecimal caseSize,

        // Optional
        @Size(max = 1000, message = "Details must be at most 1000 characters")
        String details,

        @NotNull(message = "Please enter the quantity in stock")
        @Min(value = 0, message = "Quantity can't be negative")
        Integer initialQuantity
) {
}
