package com.eyatrooz.watch_store.common.ratelimit;

public interface RateLimiter {

    void check(String key, RateLimitProperties.Limit limit);
}
