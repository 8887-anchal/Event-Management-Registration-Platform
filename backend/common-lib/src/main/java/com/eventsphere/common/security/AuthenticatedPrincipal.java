package com.eventsphere.common.security;

/**
 * Immutable authenticated user context extracted from a verified JWT.
 */
public record AuthenticatedPrincipal(
        Long accountId,
        Long orgId,
        String email,
        Role role,
        String jti,
        long expiresAtEpochMillis,
        String orgName
) {
    public AuthenticatedPrincipal(Long accountId, Long orgId, String email, Role role, String jti, long expiresAtEpochMillis) {
        this(accountId, orgId, email, role, jti, expiresAtEpochMillis, null);
    }

    public boolean isPlatformAdmin() {
        return role == Role.PLATFORM_ADMIN;
    }

    public boolean isOrgAdmin() {
        return role == Role.ORG_ADMIN;
    }
}
