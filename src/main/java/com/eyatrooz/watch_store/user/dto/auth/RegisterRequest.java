package com.eyatrooz.watch_store.user.dto.auth;

import com.eyatrooz.watch_store.common.validation.password.Password;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @Password
        String password,

        @Email(message = "Please enter a valid email address")
        @NotBlank(message = "Please enter your email address")
        @Size(max = 255, message = "Email must be at most 255 characters")
        String email

) {

    // Trim before validation, so an email typed with surrounding spaces isn't rejected by @Email
    public RegisterRequest {
        if (email != null) email = email.trim();
    }
}
