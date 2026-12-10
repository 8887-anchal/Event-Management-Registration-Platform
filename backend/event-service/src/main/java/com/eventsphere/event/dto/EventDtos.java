package com.eventsphere.event.dto;

import com.eventsphere.event.entity.EventMode;
import com.eventsphere.event.entity.EventStatus;
import com.eventsphere.event.entity.FieldType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

public final class EventDtos {

    private EventDtos() {
    }

    public record CreateOrUpdateEventRequest(
            @NotBlank(message = "Event title is required")
            @Size(min = 3, max = 180)
            String title,

            @Size(max = 180)
            String slug,

            @NotBlank(message = "Description is required")
            @Size(max = 10000)
            String description,

            @NotBlank(message = "Category is required")
            @Size(max = 80)
            String category,

            @NotNull(message = "Event date is required")
            LocalDate eventDate,

            @NotNull(message = "Start time is required")
            LocalTime startTime,

            @NotNull(message = "End time is required")
            LocalTime endTime,

            @NotNull(message = "Event mode is required")
            EventMode mode,

            @NotBlank(message = "Venue or online meeting location is required")
            @Size(max = 300)
            String venueLocation,

            @NotBlank(message = "Organizer name is required")
            @Size(max = 150)
            String organizerName,

            @NotBlank(message = "Contact email is required")
            @Email(message = "Invalid contact email")
            String contactEmail,

            @Size(max = 30)
            String contactPhone,

            @Size(max = 500)
            String bannerUrl,

            @Size(max = 500)
            String logoUrl,

            List<@Size(max = 500) String> galleryUrls,

            @Size(max = 500)
            String promoVideoUrl,

            @Min(value = 1, message = "Maximum registrations must be at least 1")
            Integer maxRegistrations,

            @NotNull(message = "Registration start date/time is required")
            Instant registrationStart,

            @NotNull(message = "Registration end date/time is required")
            Instant registrationEnd
    ) {
    }

    public record LandingSectionDto(
            @NotBlank String id,
            @NotBlank String type,
            @NotBlank String title,
            boolean visible,
            int orderIndex,
            Map<String, Object> content
    ) {
    }

    public record LandingConfigDto(
            @NotBlank String templateId,
            @NotBlank @Size(max = 200) String heroTitle,
            @Size(max = 400) String heroSubtitle,
            @Size(max = 5000) String heroDescription,
            List<String> highlights,
            @NotBlank String primaryColor,
            @NotBlank String accentColor,
            @NotBlank String backgroundColor,
            @NotBlank String textColor,
            @NotBlank String fontFamily,
            @Size(max = 500) String customBannerUrl,
            @Valid List<LandingSectionDto> sections
    ) {
    }

    public record FormFieldDto(
            Long id,
            @NotBlank @Size(max = 80) String fieldKey,
            @NotBlank @Size(max = 150) String label,
            @NotNull FieldType fieldType,
            boolean required,
            @Size(max = 200) String placeholder,
            List<String> options,
            Map<String, Object> validationRules,
            int sortOrder
    ) {
    }

    public record TicketCategoryDto(
            Long id,
            @NotBlank @Size(max = 100) String name,
            @Size(max = 400) String description,
            @Min(value = 1, message = "Capacity must be at least 1") int capacity,
            int registeredCount,
            int remainingSeats,
            int sortOrder,
            boolean active
    ) {
    }

    public record EventSummaryResponse(
            Long id,
            Long organizationId,
            String organizationName,
            String title,
            String slug,
            String description,
            String category,
            LocalDate eventDate,
            LocalTime startTime,
            LocalTime endTime,
            EventMode mode,
            String venueLocation,
            String bannerUrl,
            String logoUrl,
            Integer maxRegistrations,
            int totalRegistrations,
            Instant registrationStart,
            Instant registrationEnd,
            EventStatus status,
            boolean orgActive,
            boolean registrationOpen,
            String registrationClosedReason,
            Instant createdAt
    ) {
    }

    public record EventDetailResponse(
            Long id,
            Long organizationId,
            String organizationName,
            String title,
            String slug,
            String description,
            String category,
            LocalDate eventDate,
            LocalTime startTime,
            LocalTime endTime,
            EventMode mode,
            String venueLocation,
            String organizerName,
            String contactEmail,
            String contactPhone,
            String bannerUrl,
            String logoUrl,
            List<String> galleryUrls,
            String promoVideoUrl,
            Integer maxRegistrations,
            int totalRegistrations,
            Instant registrationStart,
            Instant registrationEnd,
            EventStatus status,
            String takedownReason,
            boolean orgActive,
            boolean registrationOpen,
            String registrationClosedReason,
            LandingConfigDto landingConfig,
            List<FormFieldDto> formFields,
            List<TicketCategoryDto> ticketCategories,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record OrgDashboardResponse(
            long totalEvents,
            long activeEvents,
            long totalRegistrations,
            List<EventSummaryResponse> upcomingEvents,
            List<EventSummaryResponse> pastEvents
    ) {
    }

    public record EventStatusUpdateRequest(@NotNull EventStatus status) {
    }

    public record ReserveSeatRequest(@NotNull Long ticketCategoryId) {
    }

    public record ReserveSeatResponse(
            Long eventId,
            Long organizationId,
            String organizationName,
            String eventTitle,
            String eventSlug,
            LocalDate eventDate,
            LocalTime startTime,
            LocalTime endTime,
            EventMode mode,
            String venueLocation,
            Long ticketCategoryId,
            String ticketCategoryName,
            List<FormFieldDto> formFields
    ) {
    }

    public record ReportEventRequest(
            @NotBlank @Email String reporterEmail,
            @NotBlank @Size(min = 10, max = 1000) String reason
    ) {
    }

    public record TakedownRequest(boolean takenDown, @Size(max = 500) String reason) {
    }
}
