package com.eyatrooz.watch_store.order.dto.request;

import com.eyatrooz.watch_store.common.validation.phone.Phone;
import com.eyatrooz.watch_store.user.dto.address.AddressRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;

// Used as the request body when a logged-in customer places an order
public record PlaceOrderRequest(

        // A saved address, or a new one: exactly one of the two
        Long addressId,

        @Valid
        AddressRequest newAddress,

        // Only used with newAddress; missing means false
        Boolean saveAddress,

        @Phone
        @NotBlank(message = "Please enter your phone number")
        String phone,

        // Missing means false
        Boolean savePhone
) {

    @AssertTrue(message = "Please choose an address or enter a new one")
    public boolean isAddressChosen() {
        // this method returns true if:
        return addressId != null || newAddress != null;
    }

    // It asks whether at least one of the two is empty, which means they are not both sent.
    @AssertTrue(message = "Please choose a saved address or enter a new one, not both")
    public boolean isSingleAddress() {
        return addressId == null || newAddress == null;
    }
}
