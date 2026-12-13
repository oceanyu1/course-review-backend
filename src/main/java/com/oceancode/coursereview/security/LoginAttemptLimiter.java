package com.oceancode.coursereview.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Locale;

/**
 * Slows down password guessing by limiting failed logins per email address.
 * Counts are kept in memory, so they reset on restart and aren't shared between instances.
 */
@Component
public class LoginAttemptLimiter {

    public static final int MAX_ATTEMPTS = 10;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    // Bounded so that guessing against endless made-up emails can't use up the heap
    private static final int MAX_TRACKED_EMAILS = 10_000;

    private final Cache<String, Integer> attempts;

    @Autowired
    public LoginAttemptLimiter() {
        this(Ticker.systemTicker());
    }

    LoginAttemptLimiter(Ticker ticker) {
        attempts = Caffeine.newBuilder()
                .expireAfterWrite(LOCK_DURATION)
                .maximumSize(MAX_TRACKED_EMAILS)
                .ticker(ticker)
                .build();
    }

    /**
     * Counts an attempt and returns whether it may go ahead. Call this before checking the
     * password, so that a burst of simultaneous guesses can't slip past the limit.
     */
    public boolean tryAttempt(String email) {
        String key = toKey(email);
        Integer used = attempts.getIfPresent(key);
        if (used != null && used >= MAX_ATTEMPTS) {
            return false; // Not counted, so retrying while locked doesn't extend the lock
        }
        return attempts.asMap().merge(key, 1, Integer::sum) <= MAX_ATTEMPTS;
    }

    public void reset(String email) {
        attempts.invalidate(toKey(email));
    }

    private static String toKey(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
