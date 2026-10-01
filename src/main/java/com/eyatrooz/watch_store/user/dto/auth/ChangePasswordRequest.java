package com.eyatrooz.watch_store.user.dto.auth;

import com.eyatrooz.watch_store.common.validation.password.Password;
import jakarta.validation.constraints.NotBlank;

public record ChangePasswordRequest(

        @NotBlank(message = "Please enter your current password")
        String currentPassword,

        @Password
        String newPassword
) {
}
