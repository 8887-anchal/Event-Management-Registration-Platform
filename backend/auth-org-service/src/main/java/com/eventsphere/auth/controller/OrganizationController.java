package com.eventsphere.auth.controller;

import com.eventsphere.auth.dto.AuthDtos.OrganizationResponse;
import com.eventsphere.auth.dto.AuthDtos.PublicOrganizationResponse;
import com.eventsphere.auth.dto.AuthDtos.UpdateOrganizationRequest;
import com.eventsphere.auth.service.AuthOrgService;
import com.eventsphere.common.security.AuthenticatedPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/organizations")
public class OrganizationController {

    private final AuthOrgService authOrgService;

    public OrganizationController(AuthOrgService authOrgService) {
        this.authOrgService = authOrgService;
    }

    @GetMapping("/public/{orgId}")
    public ResponseEntity<PublicOrganizationResponse> getPublicOrganization(@PathVariable Long orgId) {
        return ResponseEntity.ok(authOrgService.getPublicOrganization(orgId));
    }

    @PutMapping(value = "/me", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<OrganizationResponse> updateMeJson(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody UpdateOrganizationRequest request
    ) {
        return ResponseEntity.ok(authOrgService.updateProfile(principal, request, null));
    }

    @PutMapping(value = "/me", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<OrganizationResponse> updateMeMultipart(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestPart("data") UpdateOrganizationRequest request,
            @RequestPart(value = "logo", required = false) MultipartFile logo
    ) {
        return ResponseEntity.ok(authOrgService.updateProfile(principal, request, logo));
    }
}
