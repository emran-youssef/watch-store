package com.eyatrooz.watch_store.order.dto.request;

import java.util.List;
import java.util.Objects;

import com.eyatrooz.watch_store.common.validation.phone.Phone;
import com.eyatrooz.watch_store.user.dto.address.AddressRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Used as the request body when a guest places an order
public record GuestPlaceOrderRequest(

        @NotBlank(message = "Please enter your full name")
        @Size(max = 200, message = "Full name must be at most 200 characters")
        String fullName,

        @Email(message = "Please enter a valid email address")
        @NotBlank(message = "Please enter your email address")
        @Size(max = 255, message = "Email must be at most 255 characters")
        String email,

        @Phone
        @NotBlank(message = "Please enter your phone number")
        String phone,

        @Valid
        @NotNull(message = "Please enter your address")
        AddressRequest address,

        // The cart a guest keeps in the browser
        @Valid
        @NotEmpty(message = "Your cart is empty")
        List<GuestOrderItemRequest> items
) {

    // Trim before validation, so an email typed with surrounding spaces isn't rejected by @Email
    public GuestPlaceOrderRequest {
        if (email != null)
            email = email.trim();
    }

    @AssertTrue(message = "A product can appear only once in your order")
    public boolean isEachProductOnce() {
        if (items == null)
            return true;

        var productIds = items.stream()
                .filter(Objects::nonNull)
                .map(GuestOrderItemRequest::productId)
                .filter(Objects::nonNull)
                .toList();

        return productIds.stream().distinct().count() == productIds.size();
    }
}
