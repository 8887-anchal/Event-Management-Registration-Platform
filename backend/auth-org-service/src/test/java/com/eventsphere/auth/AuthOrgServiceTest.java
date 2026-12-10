package com.eventsphere.auth;

import com.eventsphere.auth.dto.AuthDtos.AuthResponse;
import com.eventsphere.auth.dto.AuthDtos.LoginRequest;
import com.eventsphere.auth.dto.AuthDtos.SignupRequest;
import com.eventsphere.auth.repository.OrganizationRepository;
import com.eventsphere.auth.repository.RevokedTokenRepository;
import com.eventsphere.auth.service.AuthOrgService;
import com.eventsphere.common.security.AuthenticatedPrincipal;
import com.eventsphere.common.security.JwtTokenService;
import com.eventsphere.common.security.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class AuthOrgServiceTest {

    @Autowired
    private AuthOrgService authOrgService;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Autowired
    private RevokedTokenRepository revokedTokenRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void signupHashesPasswordAndGeneratesValidJwt() {
        SignupRequest req = new SignupRequest(
                "Cloud Builders Club",
                "cloud@builders.test",
                "+91-9988776655",
                "StrongPass@123",
                null,
                "Developer community"
        );

        AuthResponse response = authOrgService.signup(req, null);
        assertThat(response.token()).isNotBlank();
        assertThat(response.organization().role()).isEqualTo(Role.ORG_ADMIN);

        var stored = organizationRepository.findByEmailIgnoreCase("cloud@builders.test").orElseThrow();
        assertThat(stored.getPasswordHash()).isNotEqualTo("StrongPass@123");
        assertThat(passwordEncoder.matches("StrongPass@123", stored.getPasswordHash())).isTrue();

        AuthenticatedPrincipal principal = jwtTokenService.parseAndValidate(response.token());
        assertThat(principal.orgId()).isEqualTo(stored.getId());
        assertThat(principal.role()).isEqualTo(Role.ORG_ADMIN);
    }

    @Test
    void deactivatedOrganizationCannotLoginAndLogoutRevokesToken() {
        AuthResponse signup = authOrgService.signup(new SignupRequest(
                "Suspend Test Org",
                "suspend@org.test",
                "+1-555-0199",
                "Password@123",
                null,
                "Test org"
        ), null);

        AuthenticatedPrincipal principal = jwtTokenService.parseAndValidate(signup.token());
        authOrgService.logout(principal);
        assertThat(revokedTokenRepository.existsById(principal.jti())).isTrue();

        authOrgService.updateOrganizationStatus(signup.organization().id(), false);
        assertThatThrownBy(() -> authOrgService.login(new LoginRequest("suspend@org.test", "Password@123"), false))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("deactivated");
    }
}
