package com.eyatrooz.watch_store.user.dto.auth;

import org.springframework.http.ResponseCookie;

public record LoginResult(
        AuthSession session,
        ResponseCookie cookie

) {
}
