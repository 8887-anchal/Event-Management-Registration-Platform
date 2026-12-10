package com.eventsphere.registration.controller;

import com.eventsphere.registration.dto.RegistrationDtos.AdminRegistrationSummary;
import com.eventsphere.registration.service.RegistrationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/registrations")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class AdminRegistrationController {

    private final RegistrationService registrationService;

    public AdminRegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping("/summary")
    public ResponseEntity<AdminRegistrationSummary> getSummary() {
        return ResponseEntity.ok(registrationService.getAdminSummary());
    }
}
