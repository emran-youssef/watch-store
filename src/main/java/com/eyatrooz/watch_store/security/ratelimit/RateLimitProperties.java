package com.eyatrooz.watch_store.security.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

// The app.rate-limit settings from application.yaml
@ConfigurationProperties("app.rate-limit")
public record RateLimitProperties(
        Limit guestOrder,
        Limit customerOrder,
        Limit register,
        Limit login,
        Limit changePassword,
        Limit registerCode,
        Limit recommendation) {

    // How many requests are allowed in one time window
    public record Limit(int requests, Duration window) {
    }
}
