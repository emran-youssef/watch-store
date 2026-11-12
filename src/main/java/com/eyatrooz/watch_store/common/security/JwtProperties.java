package com.eyatrooz.watch_store.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

// The app.jwt settings from application.yaml
@ConfigurationProperties("app.jwt")
public record JwtProperties(
        String secret,
        Duration lifetime,
        Duration refreshLifetime) {
}
