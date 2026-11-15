package com.eyatrooz.watch_store.user.service.auth;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Duration;

// Keeps register codes in memory; a restart loses them, so the user sends a new one
@Component
public class RegisterCodeStore {

    private final SecureRandom random = new SecureRandom();

    // One code per email; deleted 5 minutes after it was made
    private final Cache<String, String> codes = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(5))
            .build();

    // Makes a new 6-digit code, like 048291; it replaces the email's older code
    public String newCode(String email) {
        String code = String.format("%06d", random.nextInt(1_000_000));
        codes.put(email, code);
        return code;
    }

    // True if the code is the email's newest one; a right code is deleted so it works once
    public boolean useCode(String email, String code) {
        // remove(key, value): deletes the email's entry only if its saved code equals this code
        return code != null && codes.asMap().remove(email, code);
    }
}
