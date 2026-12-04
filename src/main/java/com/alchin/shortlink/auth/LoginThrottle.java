package com.alchin.shortlink.auth;

import com.alchin.shortlink.common.ApiException;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Limits failed sign-ins per account, complementing the per-IP rate limit: guessing one
 * account's password from many addresses is blocked after {@link #MAX_FAILURES} failures for
 * {@link #WINDOW}. The lock lifts on its own; a successful sign-in resets the counter.
 */
@Component
public class LoginThrottle {
    static final int MAX_FAILURES = 10;
    static final Duration WINDOW = Duration.ofMinutes(15);

    private final Cache<String, AtomicInteger> failures;

    public LoginThrottle() {
        this(Caffeine.newBuilder().maximumSize(100_000).expireAfterWrite(WINDOW).build());
    }

    LoginThrottle(Cache<String, AtomicInteger> failures) {
        this.failures = failures;
    }

    public void checkAllowed(String email) {
        AtomicInteger count = failures.getIfPresent(email);
        if (count != null && count.get() >= MAX_FAILURES) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many failed sign-in attempts for this account. Please wait 15 minutes or reset your password.");
        }
    }

    public void recordFailure(String email) {
        failures.asMap().computeIfAbsent(email, e -> new AtomicInteger()).incrementAndGet();
    }

    public void recordSuccess(String email) {
        failures.invalidate(email);
    }
}
