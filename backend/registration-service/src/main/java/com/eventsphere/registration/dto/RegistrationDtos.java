package com.eventsphere.registration.dto;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class RegistrationDtos {

    private RegistrationDtos() {
    }

    public record SubmitRegistrationRequest(
            @NotNull(message = "Please select a ticket category")
            Long ticketCategoryId,
            @NotNull(message = "Form answers are required")
            Map<String, Object> answers
    ) {
    }

    public record FormFieldSchema(
            Long id,
            String fieldKey,
            String label,
            String fieldType,
            boolean required,
            String placeholder,
            List<String> options,
            Map<String, Object> validationRules,
            int sortOrder
    ) {
    }

    public record ReservedSeatSnapshot(
            Long eventId,
            Long organizationId,
            String organizationName,
            String eventTitle,
            String eventSlug,
            String eventDate,
            String startTime,
            String endTime,
            String mode,
            String venueLocation,
            Long ticketCategoryId,
            String ticketCategoryName,
            List<FormFieldSchema> formFields
    ) {
    }

    public record EventSummarySnapshot(
            Long id,
            Long organizationId,
            String organizationName,
            String title,
            String slug,
            Integer maxRegistrations,
            int totalRegistrations,
            List<TicketCategorySnapshot> ticketCategories,
            List<FormFieldSchema> formFields
    ) {
    }

    public record TicketCategorySnapshot(
            Long id,
            String name,
            int capacity,
            int registeredCount,
            int remainingSeats,
            boolean active
    ) {
    }

    public record RegistrationResponse(
            Long id,
            String registrationCode,
            Long eventId,
            String eventSlug,
            String eventTitle,
            String eventDate,
            String eventTimeRange,
            String venueLocation,
            Long organizationId,
            String organizationName,
            Long ticketCategoryId,
            String ticketCategoryName,
            String attendeeName,
            String attendeeEmail,
            String attendeePhone,
            Map<String, Object> answers,
            String qrPayload,
            boolean checkedIn,
            Instant checkedInAt,
            Instant createdAt
    ) {
    }

    public record TicketCategoryStat(
            Long ticketCategoryId,
            String ticketCategoryName,
            int capacity,
            int registeredCount,
            int remainingSeats
    ) {
    }

    public record DailyRegistrationPoint(
            String date,
            long count
    ) {
    }

    public record EventAnalyticsResponse(
            Long eventId,
            long totalRegistrations,
            int totalCapacity,
            int totalRemainingSeats,
            long checkedInCount,
            List<TicketCategoryStat> categoryBreakdown,
            List<DailyRegistrationPoint> registrationsOverTime
    ) {
    }

    public record AdminRegistrationSummary(long totalRegistrations) {
    }
}
