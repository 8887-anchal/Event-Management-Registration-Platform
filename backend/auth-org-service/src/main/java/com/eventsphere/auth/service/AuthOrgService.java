package com.eventsphere.auth.service;

import com.eventsphere.auth.dto.AuthDtos.*;
import com.eventsphere.auth.entity.Organization;
import com.eventsphere.auth.entity.RevokedToken;
import com.eventsphere.auth.repository.OrganizationRepository;
import com.eventsphere.auth.repository.RevokedTokenRepository;
import com.eventsphere.auth.security.LoginAttemptLimiter;
import com.eventsphere.common.events.KafkaTopics;
import com.eventsphere.common.events.OrganizationStatusChangedEvent;
import com.eventsphere.common.events.TokenRevokedEvent;
import com.eventsphere.common.security.AuthenticatedPrincipal;
import com.eventsphere.common.security.JwtTokenService;
import com.eventsphere.common.security.Role;
import com.eventsphere.common.util.SecuritySanitizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

@Service
public class AuthOrgService {

    private static final Logger log = LoggerFactory.getLogger(AuthOrgService.class);

    private final OrganizationRepository organizationRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final LogoStorageService logoStorageService;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final LoginAttemptLimiter loginAttemptLimiter;

    public AuthOrgService(
            OrganizationRepository organizationRepository,
            RevokedTokenRepository revokedTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            LogoStorageService logoStorageService,
            KafkaTemplate<String, Object> kafkaTemplate,
            LoginAttemptLimiter loginAttemptLimiter
    ) {
        this.organizationRepository = organizationRepository;
        this.revokedTokenRepository = revokedTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.logoStorageService = logoStorageService;
        this.kafkaTemplate = kafkaTemplate;
        this.loginAttemptLimiter = loginAttemptLimiter;
    }

    @Transactional
    public AuthResponse signup(SignupRequest request, MultipartFile logoFile) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (organizationRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        if (!SecuritySanitizer.isSafeHttpOrRelativeUrl(request.logoUrl())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid logo URL");
        }

        String logoUrl = request.logoUrl();
        if (logoFile != null && !logoFile.isEmpty()) {
            logoUrl = logoStorageService.storeLogo(logoFile);
        }

        Organization org = new Organization();
        org.setName(request.name().trim());
        org.setSlug(generateUniqueSlug(request.name()));
        org.setEmail(normalizedEmail);
        org.setPhone(request.phone().trim());
        org.setPasswordHash(passwordEncoder.encode(request.password()));
        org.setLogoUrl(logoUrl);
        org.setDescription(request.description() == null ? null : request.description().trim());
        org.setRole(Role.ORG_ADMIN);
        org.setActive(true);

        Organization saved = organizationRepository.save(org);
        String token = jwtTokenService.generateToken(saved.getId(), saved.getId(), saved.getEmail(), saved.getRole(), saved.getName());
        return new AuthResponse(token, jwtTokenService.getExpirationMs(), OrganizationResponse.from(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request, boolean adminLogin) {
        if (loginAttemptLimiter.isLocked(request.email())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many failed attempts. Please try again in a few minutes");
        }
        Organization org = organizationRepository.findByEmailIgnoreCase(request.email().trim()).orElse(null);

        if (org == null || !passwordEncoder.matches(request.password(), org.getPasswordHash())) {
            loginAttemptLimiter.recordFailure(request.email());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        loginAttemptLimiter.recordSuccess(request.email());

        if (adminLogin && org.getRole() != Role.PLATFORM_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Platform administrator credentials required");
        }
        if (!adminLogin && org.getRole() == Role.PLATFORM_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Please sign in via the Admin Login portal");
        }
        if (!org.isActive()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your organization account has been deactivated by an administrator");
        }

        Long orgIdClaim = org.getRole() == Role.ORG_ADMIN ? org.getId() : null;
        String token = jwtTokenService.generateToken(org.getId(), orgIdClaim, org.getEmail(), org.getRole(), org.getName());
        return new AuthResponse(token, jwtTokenService.getExpirationMs(), OrganizationResponse.from(org));
    }

    @Transactional
    public void logout(AuthenticatedPrincipal principal) {
        if (principal == null || principal.jti() == null) {
            return;
        }
        revokedTokenRepository.save(new RevokedToken(principal.jti(), principal.expiresAtEpochMillis()));
        publishSafely(KafkaTopics.AUTH_TOKEN_REVOKED, principal.jti(),
                new TokenRevokedEvent(principal.jti(), principal.expiresAtEpochMillis()));
    }

    @Transactional(readOnly = true)
    public OrganizationResponse getCurrentProfile(AuthenticatedPrincipal principal) {
        Organization org = organizationRepository.findById(principal.accountId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
        return OrganizationResponse.from(org);
    }

    @Transactional(readOnly = true)
    public PublicOrganizationResponse getPublicOrganization(Long orgId) {
        return organizationRepository.findById(orgId)
                .filter(org -> org.getRole() == Role.ORG_ADMIN && org.isActive())
                .map(PublicOrganizationResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found"));
    }

    @Transactional
    public OrganizationResponse updateProfile(AuthenticatedPrincipal principal, UpdateOrganizationRequest request, MultipartFile logoFile) {
        Organization org = organizationRepository.findById(principal.accountId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found"));
        if (!SecuritySanitizer.isSafeHttpOrRelativeUrl(request.logoUrl())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid logo URL");
        }

        org.setName(request.name().trim());
        org.setPhone(request.phone().trim());
        org.setDescription(request.description() == null ? null : request.description().trim());
        if (logoFile != null && !logoFile.isEmpty()) {
            org.setLogoUrl(logoStorageService.storeLogo(logoFile));
        } else if (request.logoUrl() != null) {
            org.setLogoUrl(request.logoUrl().isBlank() ? null : request.logoUrl().trim());
        }
        return OrganizationResponse.from(organizationRepository.save(org));
    }

    @Transactional(readOnly = true)
    public Page<OrganizationResponse> listOrganizationsForAdmin(String search, Pageable pageable) {
        String query = (search == null || search.isBlank()) ? null : search.trim();
        return organizationRepository.searchByRole(Role.ORG_ADMIN, query, pageable)
                .map(OrganizationResponse::from);
    }

    @Transactional(readOnly = true)
    public AdminOrgSummary getAdminSummary() {
        return new AdminOrgSummary(
                organizationRepository.countByRole(Role.ORG_ADMIN),
                organizationRepository.countByRoleAndActiveTrue(Role.ORG_ADMIN)
        );
    }

    @Transactional
    public OrganizationResponse updateOrganizationStatus(Long orgId, boolean active) {
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found"));
        if (org.getRole() == Role.PLATFORM_ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot deactivate platform administrator");
        }
        org.setActive(active);
        Organization saved = organizationRepository.save(org);

        publishSafely(
                KafkaTopics.ORGANIZATION_STATUS_CHANGED,
                String.valueOf(saved.getId()),
                new OrganizationStatusChangedEvent(
                        UUID.randomUUID().toString(),
                        saved.getId(),
                        saved.getName(),
                        saved.getEmail(),
                        saved.isActive(),
                        Instant.now()
                )
        );
        return OrganizationResponse.from(saved);
    }

    private String generateUniqueSlug(String name) {
        String base = SecuritySanitizer.slugify(name);
        String candidate = base;
        int counter = 1;
        while (organizationRepository.existsBySlug(candidate)) {
            candidate = base + "-" + counter++;
        }
        return candidate;
    }

    /** Publishes only after the database commit, so consumers never see a change that was rolled back. */
    private void publishSafely(String topic, String key, Object payload) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            send(topic, key, payload);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                send(topic, key, payload);
            }
        });
    }

    private void send(String topic, String key, Object payload) {
        try {
            kafkaTemplate.send(topic, key, payload);
        } catch (Exception ex) {
            log.warn("Kafka publish failed for topic={} key={}: {}", topic, key, ex.getMessage());
        }
    }

    @Scheduled(fixedDelay = 3_600_000)
    @Transactional
    public void cleanupExpiredTokens() {
        revokedTokenRepository.deleteExpired(System.currentTimeMillis());
    }
}
