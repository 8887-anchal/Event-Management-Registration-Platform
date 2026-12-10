package com.eventsphere.event.controller;

import com.eventsphere.event.dto.EventDtos.EventDetailResponse;
import com.eventsphere.event.dto.EventDtos.EventSummaryResponse;
import com.eventsphere.event.dto.EventDtos.ReportEventRequest;
import com.eventsphere.event.service.EventManagementService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/public/events")
public class PublicEventController {

    private final EventManagementService eventService;

    public PublicEventController(EventManagementService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public ResponseEntity<Page<EventSummaryResponse>> listPublicEvents(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ResponseEntity.ok(eventService.listPublicEvents(
                search, category, PageRequest.of(Math.max(page, 0), Math.max(1, Math.min(size, 50)))
        ));
    }

    @GetMapping("/{slug}")
    public ResponseEntity<EventDetailResponse> getPublicEvent(@PathVariable String slug) {
        return ResponseEntity.ok(eventService.getPublicEventBySlug(slug));
    }

    @PostMapping("/{slug}/report")
    public ResponseEntity<Map<String, String>> reportEvent(
            @PathVariable String slug,
            @Valid @RequestBody ReportEventRequest request
    ) {
        eventService.reportEvent(slug, request);
        return ResponseEntity.ok(Map.of("message", "Report submitted for administrator review"));
    }
}
