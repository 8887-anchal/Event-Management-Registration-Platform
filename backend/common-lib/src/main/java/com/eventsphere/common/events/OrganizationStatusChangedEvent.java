package com.eventsphere.common.events;

import java.time.Instant;

/**
 * Domain event published when a platform admin activates or deactivates an organization.
 */
public record OrganizationStatusChangedEvent(
        String messageId,
        Long organizationId,
        String organizationName,
        String email,
        boolean active,
        Instant occurredAt
) {
}
