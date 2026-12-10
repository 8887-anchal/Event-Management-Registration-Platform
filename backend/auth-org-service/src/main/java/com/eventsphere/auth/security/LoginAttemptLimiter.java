package com.eventsphere.auth.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Slows password guessing: after repeated failures an email is locked for a short period.
 * State is held in memory, so it applies per service instance.
 */
public class LoginAttemptLimiter {

    static final int MAX_FAILURES = 5;
    static final Duration LOCK_DURATION = Duration.ofMinutes(5);
    private static final int CLEANUP_THRESHOLD = 10_000;

    private final Clock clock;
    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

    public LoginAttemptLimiter(Clock clock) {
        this.clock = clock;
    }

    public boolean isLocked(String email) {
        Attempts current = attempts.get(key(email));
        return current != null && current.failures() >= MAX_FAILURES && !isExpired(current);
    }

    public void recordFailure(String email) {
        if (attempts.size() >= CLEANUP_THRESHOLD) {
            attempts.values().removeIf(this::isExpired);
        }
        attempts.merge(key(email), new Attempts(1, clock.instant()), (old, first) ->
                isExpired(old) ? first : new Attempts(old.failures() + 1, first.lastFailure()));
    }

    public void recordSuccess(String email) {
        attempts.remove(key(email));
    }

    private boolean isExpired(Attempts value) {
        return clock.instant().isAfter(value.lastFailure().plus(LOCK_DURATION));
    }

    private static String key(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private record Attempts(int failures, Instant lastFailure) {
    }
}
