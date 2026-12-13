package com.oceancode.coursereview.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Ticker;

import java.time.Duration;
import java.util.Locale;

/**
 * Limits how often something can be tried per email address.
 * Counts are kept in memory, so they reset on restart and aren't shared between instances.
 */
public abstract class AttemptLimiter {

    // Bounded so that requests for endless made-up emails can't use up the heap
    private static final int MAX_TRACKED_EMAILS = 10_000;

    private final int maxAttempts;
    private final Cache<String, Integer> attempts;

    protected AttemptLimiter(int maxAttempts, Duration lockDuration, Ticker ticker) {
        this.maxAttempts = maxAttempts;
        this.attempts = Caffeine.newBuilder()
                .expireAfterWrite(lockDuration)
                .maximumSize(MAX_TRACKED_EMAILS)
                .ticker(ticker)
                .build();
    }

    /**
     * Counts an attempt and returns whether it may go ahead. Call this before doing the work,
     * so that a burst of simultaneous requests can't slip past the limit.
     */
    public boolean tryAttempt(String email) {
        String key = toKey(email);
        Integer used = attempts.getIfPresent(key);
        if (used != null && used >= maxAttempts) {
            return false; // Not counted, so retrying while locked doesn't extend the lock
        }
        return attempts.asMap().merge(key, 1, Integer::sum) <= maxAttempts;
    }

    public void reset(String email) {
        attempts.invalidate(toKey(email));
    }

    private static String toKey(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
