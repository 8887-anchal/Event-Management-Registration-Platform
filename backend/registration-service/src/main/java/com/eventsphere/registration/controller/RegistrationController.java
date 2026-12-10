package com.eventsphere.registration.controller;

import com.eventsphere.common.security.AuthenticatedPrincipal;
import com.eventsphere.registration.dto.RegistrationDtos.EventAnalyticsResponse;
import com.eventsphere.registration.dto.RegistrationDtos.RegistrationResponse;
import com.eventsphere.registration.service.RegistrationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/registrations")
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping("/recent")
    public ResponseEntity<List<RegistrationResponse>> recentRegistrations(
            @AuthenticationPrincipal AuthenticatedPrincipal principal
    ) {
        return ResponseEntity.ok(registrationService.getRecentForOrg(principal));
    }

    @GetMapping("/events/{eventId}")
    public ResponseEntity<Page<RegistrationResponse>> listParticipants(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long eventId,
            @RequestParam(required = false) Long ticketCategoryId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(registrationService.searchEventParticipants(
                principal, eventId, ticketCategoryId, fromDate, toDate, search, PageRequest.of(Math.max(page, 0), Math.max(1, Math.min(size, 100)))
        ));
    }

    @GetMapping("/events/{eventId}/analytics")
    public ResponseEntity<EventAnalyticsResponse> getAnalytics(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long eventId
    ) {
        return ResponseEntity.ok(registrationService.getEventAnalytics(principal, eventId));
    }

    @GetMapping("/events/{eventId}/export")
    public ResponseEntity<String> exportCsv(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long eventId,
            @RequestParam(required = false) Long ticketCategoryId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String search
    ) {
        String csv = registrationService.exportParticipantsCsv(principal, eventId, ticketCategoryId, fromDate, toDate, search);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"participants-event-" + eventId + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }

    @PatchMapping("/{registrationId}/check-in")
    public ResponseEntity<RegistrationResponse> checkIn(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long registrationId,
            @RequestBody Map<String, Boolean> body
    ) {
        boolean checkedIn = Boolean.TRUE.equals(body.get("checkedIn"));
        return ResponseEntity.ok(registrationService.toggleCheckIn(principal, registrationId, checkedIn));
    }
}
