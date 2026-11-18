package com.eyatrooz.watch_store.security.ratelimit;

public interface RateLimiter {
    void check(String key, RateLimitProperties.Limit limit);
}
