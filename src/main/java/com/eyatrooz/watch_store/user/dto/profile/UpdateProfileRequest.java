package com.eyatrooz.watch_store.user.dto.profile;

import com.eyatrooz.watch_store.common.validation.nullornotblank.NullOrNotBlank;
import com.eyatrooz.watch_store.common.validation.phone.Phone;
import jakarta.validation.constraints.Size;

// Partial update: only the fields that are sent get changed
public record UpdateProfileRequest(

        @NullOrNotBlank(message = "Please enter your updated first name")
        @Size(max = 100, message = "First name must be at most 100 characters")
        String firstName,

        @NullOrNotBlank(message = "Please enter your updated last name")
        @Size(max = 100, message = "Last name must be at most 100 characters")
        String lastName,

        @Phone
        @NullOrNotBlank(message = "Please enter your updated phone number")
        String phone
) {
}
