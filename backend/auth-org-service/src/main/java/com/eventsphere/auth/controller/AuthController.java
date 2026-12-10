package com.eventsphere.auth.controller;

import com.eventsphere.auth.dto.AuthDtos.*;
import com.eventsphere.auth.service.AuthOrgService;
import com.eventsphere.auth.service.LogoStorageService;
import com.eventsphere.common.security.AuthenticatedPrincipal;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthOrgService authOrgService;
    private final LogoStorageService logoStorageService;

    public AuthController(AuthOrgService authOrgService, LogoStorageService logoStorageService) {
        this.authOrgService = authOrgService;
        this.logoStorageService = logoStorageService;
    }

    @PostMapping(value = "/signup", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AuthResponse> signupJson(@Valid @RequestBody SignupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authOrgService.signup(request, null));
    }

    @PostMapping(value = "/signup", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AuthResponse> signupMultipart(
            @Valid @RequestPart("data") SignupRequest request,
            @RequestPart(value = "logo", required = false) MultipartFile logo
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authOrgService.signup(request, logo));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authOrgService.login(request, false));
    }

    @PostMapping("/admin/login")
    public ResponseEntity<AuthResponse> adminLogin(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authOrgService.login(request, true));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(@AuthenticationPrincipal AuthenticatedPrincipal principal) {
        authOrgService.logout(principal);
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    @GetMapping("/me")
    public ResponseEntity<OrganizationResponse> me(@AuthenticationPrincipal AuthenticatedPrincipal principal) {
        return ResponseEntity.ok(authOrgService.getCurrentProfile(principal));
    }

    @GetMapping("/logos/{filename}")
    public ResponseEntity<Resource> getLogo(@PathVariable String filename) {
        Resource resource = logoStorageService.loadLogo(filename);
        MediaType mediaType = filename.endsWith(".png") ? MediaType.IMAGE_PNG
                : filename.endsWith(".webp") ? MediaType.parseMediaType("image/webp")
                : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(7, TimeUnit.DAYS))
                .contentType(mediaType)
                .body(resource);
    }
}
