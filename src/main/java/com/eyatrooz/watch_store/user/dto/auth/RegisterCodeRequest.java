package com.eyatrooz.watch_store.user.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Asks for a register code; same email rules as RegisterRequest
public record RegisterCodeRequest(

        @Email(message = "Please enter a valid email address")
        @NotBlank(message = "Please enter your email address")
        @Size(max = 255, message = "Email must be at most 255 characters")
        @Pattern(regexp = ".+@(gmail|outlook|yahoo|icloud)\\.com",
                flags = Pattern.Flag.CASE_INSENSITIVE,
                message = "Please use a Gmail, Outlook, Yahoo or iCloud email address")
        String email

) {

    // Trim before validation, so an email typed with surrounding spaces isn't rejected by @Email
    public RegisterCodeRequest {
        if (email != null) email = email.trim();
    }
}
