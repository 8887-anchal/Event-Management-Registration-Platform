package com.eventsphere.auth.dto;

import com.eventsphere.auth.entity.Organization;
import com.eventsphere.common.security.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record SignupRequest(
            @NotBlank(message = "Organization name is required")
            @Size(min = 2, max = 150, message = "Organization name must be 2-150 characters")
            String name,

            @NotBlank(message = "Email is required")
            @Email(message = "Invalid email format")
            @Size(max = 180)
            String email,

            @NotBlank(message = "Phone number is required")
            @Pattern(regexp = "^[0-9+\\-()\\s]{7,20}$", message = "Invalid phone number format")
            String phone,

            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 72, message = "Password must be 8-72 characters")
            String password,

            @Size(max = 500, message = "Logo URL too long")
            String logoUrl,

            @Size(max = 2000, message = "Description must be under 2000 characters")
            String description
    ) {
    }

    public record LoginRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Invalid email format")
            String email,

            @NotBlank(message = "Password is required")
            String password
    ) {
    }

    public record UpdateOrganizationRequest(
            @NotBlank(message = "Organization name is required")
            @Size(min = 2, max = 150)
            String name,

            @NotBlank(message = "Phone number is required")
            @Pattern(regexp = "^[0-9+\\-()\\s]{7,20}$", message = "Invalid phone number format")
            String phone,

            @Size(max = 500)
            String logoUrl,

            @Size(max = 2000)
            String description
    ) {
    }

    public record OrgStatusUpdateRequest(boolean active) {
    }

    public record OrganizationResponse(
            Long id,
            String name,
            String slug,
            String email,
            String phone,
            String logoUrl,
            String description,
            Role role,
            boolean active,
            Instant createdAt
    ) {
        public static OrganizationResponse from(Organization org) {
            return new OrganizationResponse(
                    org.getId(),
                    org.getName(),
                    org.getSlug(),
                    org.getEmail(),
                    org.getPhone(),
                    org.getLogoUrl(),
                    org.getDescription(),
                    org.getRole(),
                    org.isActive(),
                    org.getCreatedAt()
            );
        }
    }

    /** What anonymous or other-tenant callers may see: no email, phone or role. */
    public record PublicOrganizationResponse(
            Long id,
            String name,
            String slug,
            String logoUrl,
            String description
    ) {
        public static PublicOrganizationResponse from(Organization org) {
            return new PublicOrganizationResponse(
                    org.getId(), org.getName(), org.getSlug(), org.getLogoUrl(), org.getDescription());
        }
    }

    public record AuthResponse(
            String token,
            long expiresInMs,
            OrganizationResponse organization
    ) {
    }

    public record AdminOrgSummary(
            long totalOrganizations,
            long activeOrganizations
    ) {
    }
}
