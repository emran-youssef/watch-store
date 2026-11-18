package com.eyatrooz.watch_store.security.ratelimit;

import jakarta.servlet.http.HttpServletRequest;

// Finds the customer's real IP behind the frontend server
public final class ClientIp {

    private ClientIp() {
    }

    // First IP in X-Forwarded-For, or the direct caller when the header is missing
    public static String from(HttpServletRequest request) {
        String header = request.getHeader("X-Forwarded-For");
        if (header != null && !header.isBlank()) {
            return header.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
