package com.eyatrooz.watch_store.security.ratelimit;

import com.eyatrooz.watch_store.common.error.exception.TooManyRequestsException;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.stream.Stream;

// Counts requests per key and blocks when the limit is reached
@Component
@EnableConfigurationProperties(RateLimitProperties.class)
public class CaffeineRateLimiter implements RateLimiter {

    // One bucket per key, e.g. "login:ali@mail.com"
    private final Cache<String, Bucket> buckets;

    public CaffeineRateLimiter(RateLimitProperties properties) {
        this.buckets = Caffeine.newBuilder()
                .expireAfterAccess(longestWindow(properties))
                .build();
    }

    @Override
    // Takes 1 token, or throws TooManyRequestsException when the bucket is empty
    public void check(String key, RateLimitProperties.Limit limit) {
        Bucket bucket = buckets.get(key, k -> newBucket(limit));
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        if (!probe.isConsumed()) {
            long waitSeconds = (probe.getNanosToWaitForRefill() + 999_999_999) / 1_000_000_000;
            throw new TooManyRequestsException(waitSeconds);
        }
    }

    // Full bucket that refills slowly over the window
    private Bucket newBucket(RateLimitProperties.Limit limit) {
        return Bucket.builder()
                .addLimit(l -> l.capacity(limit.requests()).refillGreedy(limit.requests(), limit.window()))
                .build();
    }

    // After this long unused, a bucket is full again, so it can be deleted
    private static Duration longestWindow(RateLimitProperties properties) {
        return Stream.of(
                        properties.guestOrder(),
                        properties.customerOrder(),
                        properties.register(),
                        properties.login(),
                        properties.changePassword(),
                        properties.registerCode())
                .map(RateLimitProperties.Limit::window)
                .max(Duration::compareTo)
                .orElseThrow();
    }
}
