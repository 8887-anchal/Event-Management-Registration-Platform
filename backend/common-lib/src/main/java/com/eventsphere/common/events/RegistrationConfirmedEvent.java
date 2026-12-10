package com.eventsphere.common.events;

import java.time.Instant;

/**
 * Domain event published to Kafka when a participant completes registration.
 */
public record RegistrationConfirmedEvent(
        String messageId,
        Long registrationId,
        String registrationCode,
        Long eventId,
        String eventTitle,
        String eventSlug,
        String eventDate,
        String eventTimeRange,
        String eventMode,
        String venueOrLocation,
        Long organizationId,
        String organizationName,
        String ticketCategoryName,
        String attendeeName,
        String attendeeEmail,
        String publicTicketUrl,
        Instant occurredAt
) {
}
