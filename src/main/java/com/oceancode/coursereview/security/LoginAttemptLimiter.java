package com.oceancode.coursereview.security;

import com.github.benmanes.caffeine.cache.Ticker;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Duration;

/** Slows down password guessing by limiting failed logins per account. */
@Component
public class LoginAttemptLimiter extends AttemptLimiter {

    public static final int MAX_ATTEMPTS = 10;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    @Autowired
    public LoginAttemptLimiter() {
        this(Ticker.systemTicker());
    }

    LoginAttemptLimiter(Ticker ticker) {
        super(MAX_ATTEMPTS, LOCK_DURATION, ticker);
    }
}
