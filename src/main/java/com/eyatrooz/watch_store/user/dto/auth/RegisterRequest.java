package com.eyatrooz.watch_store.user.dto.auth;

import com.eyatrooz.watch_store.common.validation.password.Password;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(


        @Email(message = "Please enter a valid email address")
        @NotBlank(message = "Please enter your email address")
        @Size(max = 255, message = "Email must be at most 255 characters")
        // Only these 4 email providers can register; upper or lower case both pass
        @Pattern(regexp = ".+@(gmail|outlook|yahoo|icloud)\\.com",
                flags = Pattern.Flag.CASE_INSENSITIVE,
                message = "Please use a Gmail, Outlook, Yahoo or iCloud email address")
        String email,

        @Password
        String password,

        // The 6-digit code sent to the email by POST /api/auth/register/code
        // @NotNull, not @NotBlank: an empty code then gets only one message, from @Pattern
        @NotNull(message = "Please enter the 6-digit code from your email")
        @Pattern(regexp = "\\d{6}", message = "Please enter the 6-digit code from your email")
        String code
) {

    // Trim before validation, so an email typed with surrounding spaces isn't rejected by @Email
    public RegisterRequest {
        if (email != null) email = email.trim();
    }
}
