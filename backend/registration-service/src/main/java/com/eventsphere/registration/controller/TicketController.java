package com.eventsphere.registration.controller;

import com.eventsphere.registration.dto.RegistrationDtos.RegistrationResponse;
import com.eventsphere.registration.service.RegistrationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final RegistrationService registrationService;

    public TicketController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping("/{registrationCode}")
    public ResponseEntity<RegistrationResponse> getTicket(@PathVariable String registrationCode) {
        return ResponseEntity.ok(registrationService.getTicketByCode(registrationCode));
    }
}
