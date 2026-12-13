package com.oceancode.coursereview.security;

import com.github.benmanes.caffeine.cache.Ticker;
import org.springframework.stereotype.Component;

import java.time.Duration;

/** Stops the site from being used to flood someone's inbox. */
@Component
public class EmailSendLimiter extends AttemptLimiter {

    public static final int MAX_EMAILS = 5;

    public EmailSendLimiter() {
        super(MAX_EMAILS, Duration.ofHours(1), Ticker.systemTicker());
    }
}
