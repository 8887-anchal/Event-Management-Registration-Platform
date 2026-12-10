package com.eventsphere.common.events;

/**
 * Centralized Apache Kafka topic identifiers across EventSphere microservices.
 */
public final class KafkaTopics {

    private KafkaTopics() {
    }

    public static final String REGISTRATION_CONFIRMED = "eventsphere.registration.confirmed";
    public static final String ORGANIZATION_STATUS_CHANGED = "eventsphere.organization.status-changed";
    public static final String AUTH_TOKEN_REVOKED = "eventsphere.auth.token-revoked";
}
