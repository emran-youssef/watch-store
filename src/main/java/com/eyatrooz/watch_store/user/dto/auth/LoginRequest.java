package com.eyatrooz.watch_store.user.dto.auth;


import jakarta.validation.constraints.NotBlank;

public record LoginRequest(

        @NotBlank(message = "Please enter your email address")
        String email,

        @NotBlank(message = "Please enter your password")
        String password
) {
}
