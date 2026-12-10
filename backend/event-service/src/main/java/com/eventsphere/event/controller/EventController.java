package com.eventsphere.event.controller;

import com.eventsphere.common.security.AuthenticatedPrincipal;
import com.eventsphere.event.dto.EventDtos.*;
import com.eventsphere.event.service.EventManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventManagementService eventService;

    public EventController(EventManagementService eventService) {
        this.eventService = eventService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<OrgDashboardResponse> getDashboard(@AuthenticationPrincipal AuthenticatedPrincipal principal) {
        return ResponseEntity.ok(eventService.getOrganizationDashboard(principal));
    }

    @PostMapping
    public ResponseEntity<EventDetailResponse> createEvent(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody CreateOrUpdateEventRequest request
    ) {
        String effectiveOrgName = principal.orgName() != null ? principal.orgName() : request.organizerName();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(eventService.createEvent(principal, effectiveOrgName, request));
    }

    @GetMapping("/{eventId}")
    public ResponseEntity<EventDetailResponse> getEvent(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long eventId
    ) {
        return ResponseEntity.ok(eventService.getEventForOwner(principal, eventId));
    }

    @PutMapping("/{eventId}")
    public ResponseEntity<EventDetailResponse> updateEvent(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long eventId,
            @Valid @RequestBody CreateOrUpdateEventRequest request
    ) {
        return ResponseEntity.ok(eventService.updateEventDetails(principal, eventId, request));
    }

    @PutMapping("/{eventId}/landing-page")
    public ResponseEntity<LandingConfigDto> updateLandingPage(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long eventId,
            @Valid @RequestBody LandingConfigDto request
    ) {
        return ResponseEntity.ok(eventService.updateLandingConfig(principal, eventId, request));
    }

    @PutMapping("/{eventId}/form-fields")
    public ResponseEntity<List<FormFieldDto>> updateFormFields(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long eventId,
            @Valid @RequestBody List<FormFieldDto> fields
    ) {
        return ResponseEntity.ok(eventService.updateFormFields(principal, eventId, fields));
    }

    @PutMapping("/{eventId}/ticket-categories")
    public ResponseEntity<List<TicketCategoryDto>> updateTicketCategories(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long eventId,
            @Valid @RequestBody List<TicketCategoryDto> categories
    ) {
        return ResponseEntity.ok(eventService.updateTicketCategories(principal, eventId, categories));
    }

    @PatchMapping("/{eventId}/status")
    public ResponseEntity<EventDetailResponse> updateStatus(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long eventId,
            @Valid @RequestBody EventStatusUpdateRequest request
    ) {
        return ResponseEntity.ok(eventService.updateStatus(principal, eventId, request.status()));
    }

    @DeleteMapping("/{eventId}")
    public ResponseEntity<Void> deleteEvent(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long eventId
    ) {
        eventService.deleteEvent(principal, eventId);
        return ResponseEntity.noContent().build();
    }
}
