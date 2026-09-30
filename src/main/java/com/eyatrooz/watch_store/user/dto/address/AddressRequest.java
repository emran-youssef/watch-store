package com.eyatrooz.watch_store.user.dto.address;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddressRequest(

        @NotBlank(message = "Please enter your city")
        @Size(max = 100, message = "City must be at most 100 characters")
        String city,

        @NotBlank(message = "Please enter your street")
        @Size(max = 255, message = "Street must be at most 255 characters")
        String street,

        @Size(max = 20, message = "Building number must be at most 20 characters")
        String buildingNumber,

        @Size(max = 500, message = "Notes must be at most 500 characters")
        String notes
) {
}
