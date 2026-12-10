package com.eventsphere.event.controller;

import com.eventsphere.event.dto.EventDtos.EventDetailResponse;
import com.eventsphere.event.dto.EventDtos.ReserveSeatRequest;
import com.eventsphere.event.dto.EventDtos.ReserveSeatResponse;
import com.eventsphere.event.service.EventManagementService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping("/api/internal/events")
public class InternalEventController {

    private final EventManagementService eventService;
    private final String internalSecret;

    public InternalEventController(
            EventManagementService eventService,
            @Value("${app.internal-secret}") String internalSecret
    ) {
        this.eventService = eventService;
        this.internalSecret = internalSecret;
    }

    @PostMapping("/{eventId}/reserve-seat")
    public ResponseEntity<ReserveSeatResponse> reserveSeat(
            @RequestHeader("X-Internal-Secret") String secret,
            @PathVariable Long eventId,
            @Valid @RequestBody ReserveSeatRequest request
    ) {
        verifySecret(secret);
        return ResponseEntity.ok(eventService.reserveSeatAtomically(eventId, request.ticketCategoryId()));
    }

    @PostMapping("/{eventId}/release-seat")
    public ResponseEntity<Void> releaseSeat(
            @RequestHeader("X-Internal-Secret") String secret,
            @PathVariable Long eventId,
            @Valid @RequestBody ReserveSeatRequest request
    ) {
        verifySecret(secret);
        eventService.releaseSeat(eventId, request.ticketCategoryId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{eventId}/summary")
    public ResponseEntity<EventDetailResponse> getSummary(
            @RequestHeader("X-Internal-Secret") String secret,
            @PathVariable Long eventId
    ) {
        verifySecret(secret);
        return ResponseEntity.ok(eventService.getInternalEventSummary(eventId));
    }

    private void verifySecret(String provided) {
        if (provided == null || !MessageDigest.isEqual(
                provided.getBytes(StandardCharsets.UTF_8),
                internalSecret.getBytes(StandardCharsets.UTF_8)
        )) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid internal service credential");
        }
    }
}
