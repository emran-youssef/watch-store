package com.eyatrooz.watch_store.user.dto.auth;

import java.time.Instant;

// Answer for login, register and "me" endpoint: who is logged in and when the login ends
public record AuthSession(
        UserSummary user,
        Instant expiresAt
) {
}
