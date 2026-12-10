package com.eventsphere.auth.controller;

import com.eventsphere.auth.dto.AuthDtos.AdminOrgSummary;
import com.eventsphere.auth.dto.AuthDtos.OrgStatusUpdateRequest;
import com.eventsphere.auth.dto.AuthDtos.OrganizationResponse;
import com.eventsphere.auth.service.AuthOrgService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/orgs")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class AdminOrganizationController {

    private final AuthOrgService authOrgService;

    public AdminOrganizationController(AuthOrgService authOrgService) {
        this.authOrgService = authOrgService;
    }

    @GetMapping
    public ResponseEntity<Page<OrganizationResponse>> listOrganizations(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(authOrgService.listOrganizationsForAdmin(
                search, PageRequest.of(Math.max(page, 0), Math.max(1, Math.min(size, 100)))
        ));
    }

    @GetMapping("/summary")
    public ResponseEntity<AdminOrgSummary> getSummary() {
        return ResponseEntity.ok(authOrgService.getAdminSummary());
    }

    @PatchMapping("/{orgId}/status")
    public ResponseEntity<OrganizationResponse> updateStatus(
            @PathVariable Long orgId,
            @RequestBody OrgStatusUpdateRequest request
    ) {
        return ResponseEntity.ok(authOrgService.updateOrganizationStatus(orgId, request.active()));
    }
}
