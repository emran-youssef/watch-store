package com.eyatrooz.watch_store.user.dto.profile;

import com.eyatrooz.watch_store.common.validation.phone.Phone;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProfileRequest(

        @NotBlank(message = "Please enter your first name")
        @Size(max = 100, message = "First name must be at most 100 characters")
        String firstName,

        @NotBlank(message = "Please enter your last name")
        @Size(max = 100, message = "Last name must be at most 100 characters")
        String lastName,

        @Phone
        @NotBlank(message = "Please enter your phone number")
        String phone
) {
}
