package com.eventsphere.common.events;

/**
 * Event broadcast via Kafka when a user logs out so API gateway and services revoke the JWT immediately.
 */
public record TokenRevokedEvent(
        String jti,
        long expiresAtEpochMillis
) {
}
