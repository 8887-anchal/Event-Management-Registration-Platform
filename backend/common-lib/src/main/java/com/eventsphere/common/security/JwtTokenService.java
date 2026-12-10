package com.eventsphere.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Date;
import java.util.UUID;

/**
 * Shared stateless HMAC-SHA256 JWT token issuer and verifier.
 */
public class JwtTokenService {

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtTokenService(String rawSecret, long expirationMs) {
        if (rawSecret == null || rawSecret.isBlank()) {
            throw new IllegalArgumentException("JWT secret must not be empty");
        }
        this.signingKey = Keys.hmacShaKeyFor(deriveKeyBytes(rawSecret));
        this.expirationMs = expirationMs;
    }

    private static byte[] deriveKeyBytes(String rawSecret) {
        byte[] bytes = rawSecret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length >= 32) {
            return bytes;
        }
        try {
            // Deterministically expand short dev secrets to 256 bits for HS256 compatibility.
            return MessageDigest.getInstance("SHA-256").digest(bytes);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public String generateToken(Long accountId, Long orgId, String email, Role role) {
        return generateToken(accountId, orgId, email, role, null);
    }

    public String generateToken(Long accountId, Long orgId, String email, Role role, String orgName) {
        long now = System.currentTimeMillis();
        Date issuedAt = new Date(now);
        Date expiresAt = new Date(now + expirationMs);
        String jti = UUID.randomUUID().toString();

        var builder = Jwts.builder()
                .id(jti)
                .subject(String.valueOf(accountId))
                .claim("email", email)
                .claim("role", role.name())
                .issuedAt(issuedAt)
                .expiration(expiresAt);

        if (orgId != null) {
            builder.claim("orgId", orgId);
        }

        if (orgName != null) {
            builder.claim("orgName", orgName);
        }

        return builder.signWith(signingKey).compact();
    }

    public AuthenticatedPrincipal parseAndValidate(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Long accountId = Long.parseLong(claims.getSubject());
        Object orgClaim = claims.get("orgId");
        Long orgId = orgClaim == null ? null : ((Number) orgClaim).longValue();
        String email = claims.get("email", String.class);
        Role role = Role.valueOf(claims.get("role", String.class));
        String jti = claims.getId();
        long expiresAt = claims.getExpiration().getTime();

        return new AuthenticatedPrincipal(accountId, orgId, email, role, jti, expiresAt, claims.get("orgName", String.class));
    }

    public long getExpirationMs() {
        return expirationMs;
    }
}
