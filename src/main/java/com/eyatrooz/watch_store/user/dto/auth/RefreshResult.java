package com.eyatrooz.watch_store.user.dto.auth;

import org.springframework.http.ResponseCookie;

// What refresh gives back: the session for the body and the new access cookie
public record RefreshResult(
        AuthSession session,
        ResponseCookie accessCookie
) {
}
