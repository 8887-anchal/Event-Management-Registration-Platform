package com.eventsphere.auth.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class LoginAttemptLimiterTest {

    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T00:00:00Z");

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    private final MutableClock clock = new MutableClock();
    private final LoginAttemptLimiter limiter = new LoginAttemptLimiter(clock);

    @Test
    void locksAfterRepeatedFailuresAndUnlocksLater() {
        for (int i = 0; i < LoginAttemptLimiter.MAX_FAILURES; i++) {
            assertThat(limiter.isLocked("a@test.com")).isFalse();
            limiter.recordFailure("A@test.com ");
        }
        assertThat(limiter.isLocked("a@test.com")).isTrue();
        assertThat(limiter.isLocked("b@test.com")).isFalse();

        clock.now = clock.now.plus(LoginAttemptLimiter.LOCK_DURATION).plusSeconds(1);
        assertThat(limiter.isLocked("a@test.com")).isFalse();
    }

    @Test
    void successClearsFailures() {
        for (int i = 0; i < LoginAttemptLimiter.MAX_FAILURES - 1; i++) {
            limiter.recordFailure("a@test.com");
        }
        limiter.recordSuccess("a@test.com");
        limiter.recordFailure("a@test.com");
        assertThat(limiter.isLocked("a@test.com")).isFalse();
    }
}
