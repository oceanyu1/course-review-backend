package com.oceancode.coursereview.security;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;

import static com.oceancode.coursereview.security.LoginAttemptLimiter.LOCK_DURATION;
import static com.oceancode.coursereview.security.LoginAttemptLimiter.MAX_ATTEMPTS;
import static org.assertj.core.api.Assertions.assertThat;

class LoginAttemptLimiterTests {

    private static final String EMAIL = "user@cmail.carleton.ca";

    private final AtomicLong clock = new AtomicLong();
    private final LoginAttemptLimiter limiter = new LoginAttemptLimiter(clock::get);

    @Test
    void unlocksAfterLockDurationEvenIfRetriedWhileLocked() {
        useAllAttempts();
        advance(LOCK_DURATION.minusSeconds(1));
        assertThat(limiter.tryAttempt(EMAIL)).isFalse();

        advance(Duration.ofSeconds(2));
        assertThat(limiter.tryAttempt(EMAIL)).isTrue();
    }

    @Test
    void treatsEmailVariantsAsOneAccount() {
        useAllAttempts();
        assertThat(limiter.tryAttempt("USER@cmail.carleton.ca")).isFalse();
    }

    @Test
    void allowsNoMoreThanTheLimitAtOnce() {
        long allowed = IntStream.range(0, 1000).parallel().filter(i -> limiter.tryAttempt(EMAIL)).count();
        assertThat(allowed).isEqualTo(MAX_ATTEMPTS);
    }

    private void useAllAttempts() {
        for (int i = 0; i < MAX_ATTEMPTS; i++) {
            assertThat(limiter.tryAttempt(EMAIL)).isTrue();
        }
    }

    private void advance(Duration duration) {
        clock.addAndGet(duration.toNanos());
    }
}
