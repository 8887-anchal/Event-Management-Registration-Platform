package com.eventsphere.event.controller;

import com.eventsphere.event.dto.EventDtos.EventSummaryResponse;
import com.eventsphere.event.dto.EventDtos.TakedownRequest;
import com.eventsphere.event.entity.EventReportEntity;
import com.eventsphere.event.service.EventManagementService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/events")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class AdminEventController {

    private final EventManagementService eventService;

    public AdminEventController(EventManagementService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public ResponseEntity<Page<EventSummaryResponse>> listAllEvents(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(eventService.listAllEventsForAdmin(
                search, PageRequest.of(Math.max(page, 0), Math.max(1, Math.min(size, 100)))
        ));
    }

    @GetMapping("/reports")
    public ResponseEntity<List<EventReportEntity>> listReports() {
        return ResponseEntity.ok(eventService.listReportsForAdmin());
    }

    @PatchMapping("/{eventId}/takedown")
    public ResponseEntity<EventSummaryResponse> takedownEvent(
            @PathVariable Long eventId,
            @RequestBody TakedownRequest request
    ) {
        return ResponseEntity.ok(eventService.adminTakedownEvent(eventId, request));
    }
}
