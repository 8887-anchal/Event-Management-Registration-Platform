package com.eventsphere.registration;

import com.eventsphere.common.security.AuthenticatedPrincipal;
import com.eventsphere.common.security.Role;
import com.eventsphere.registration.dto.RegistrationDtos.*;
import com.eventsphere.registration.exception.GlobalExceptionHandler.DynamicValidationException;
import com.eventsphere.registration.service.EventServiceClient;
import com.eventsphere.registration.service.RegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
class RegistrationServiceTest {

    @Autowired
    private RegistrationService registrationService;

    @MockBean
    private EventServiceClient eventServiceClient;

    @MockBean
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void releasesSeatOnDynamicValidationFailureAndSanitizesCsvExport() {
        List<FormFieldSchema> fields = List.of(
                new FormFieldSchema(1L, "full_name", "Full Name", "SHORT_TEXT", true, "", List.of(), Map.of(), 0),
                new FormFieldSchema(2L, "email", "Email", "EMAIL", true, "", List.of(), Map.of(), 1),
                new FormFieldSchema(3L, "track", "Track", "DROPDOWN", true, "", List.of("Backend", "Frontend"), Map.of(), 2)
        );
        ReservedSeatSnapshot snapshot = new ReservedSeatSnapshot(
                10L, 5L, "Demo Org", "Cloud Summit", "cloud-summit",
                "2027-02-15", "10:00", "17:00", "ONLINE", "Zoom",
                99L, "VIP Pass", fields
        );

        when(eventServiceClient.reserveSeat(10L, 99L)).thenReturn(snapshot);

        // Invalid email & dropdown option should fail and trigger compensating releaseSeat
        SubmitRegistrationRequest badReq = new SubmitRegistrationRequest(
                99L, Map.of("full_name", "Alice", "email", "not-an-email", "track", "InvalidTrack")
        );
        assertThatThrownBy(() -> registrationService.registerParticipant(10L, badReq))
                .isInstanceOf(DynamicValidationException.class);
        verify(eventServiceClient, times(1)).releaseSeat(10L, 99L);

        // Valid registration with formula-like name should succeed and be sanitized in CSV export
        SubmitRegistrationRequest goodReq = new SubmitRegistrationRequest(
                99L, Map.of("full_name", "=SUM(1,2)", "email", "alice@example.com", "track", "Backend")
        );
        RegistrationResponse created = registrationService.registerParticipant(10L, goodReq);
        assertThat(created.registrationCode()).startsWith("REG-");

        when(eventServiceClient.getEventSummary(10L)).thenReturn(new EventSummarySnapshot(
                10L, 5L, "Demo Org", "Cloud Summit", "cloud-summit", 100, 1,
                List.of(new TicketCategorySnapshot(99L, "VIP Pass", 50, 1, 49, true)), fields
        ));

        AuthenticatedPrincipal owner = new AuthenticatedPrincipal(5L, 5L, "org@demo.com", Role.ORG_ADMIN, "j", 9999999999999L);
        String csv = registrationService.exportParticipantsCsv(owner, 10L, null, null, null, null);
        assertThat(csv).contains("\"'=SUM(1,2)\"");
    }
}
