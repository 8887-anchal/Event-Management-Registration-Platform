package com.eventsphere.event;

import com.eventsphere.common.security.AuthenticatedPrincipal;
import com.eventsphere.common.security.Role;
import com.eventsphere.event.dto.EventDtos.CreateOrUpdateEventRequest;
import com.eventsphere.event.dto.EventDtos.EventDetailResponse;
import com.eventsphere.event.entity.EventMode;
import com.eventsphere.event.entity.EventStatus;
import com.eventsphere.event.service.EventManagementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class EventManagementServiceTest {

    @Autowired
    private EventManagementService eventService;

    @Test
    void enforcesStrictServerSideOrgOwnershipAndAtomicCapacity() {
        AuthenticatedPrincipal orgA = new AuthenticatedPrincipal(101L, 101L, "orga@test.com", Role.ORG_ADMIN, "j1", 9999999999999L);
        AuthenticatedPrincipal orgB = new AuthenticatedPrincipal(202L, 202L, "orgb@test.com", Role.ORG_ADMIN, "j2", 9999999999999L);

        CreateOrUpdateEventRequest req = new CreateOrUpdateEventRequest(
                "Security Hackathon",
                "security-hack-2027",
                "Annual cybersecurity hackathon",
                "Hackathon",
                LocalDate.now().plusDays(10),
                LocalTime.of(9, 0),
                LocalTime.of(18, 0),
                EventMode.OFFLINE,
                "Innovation Hub",
                "Org A",
                "orga@test.com",
                "+91-9999999999",
                null,
                null,
                List.of(),
                null,
                1,
                Instant.now().minus(1, ChronoUnit.HOURS),
                Instant.now().plus(5, ChronoUnit.DAYS)
        );

        EventDetailResponse created = eventService.createEvent(orgA, "Org A", req);
        assertThat(created.slug()).isEqualTo("security-hack-2027");
        assertThat(created.ticketCategories()).hasSize(1);

        // Org B must be blocked from accessing or editing Org A's event
        assertThatThrownBy(() -> eventService.getEventForOwner(orgB, created.id()))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("only access or manage your own events");

        // Publish and test atomic capacity limit = 1
        eventService.updateStatus(orgA, created.id(), EventStatus.PUBLISHED);
        Long ticketId = created.ticketCategories().get(0).id();

        var firstSeat = eventService.reserveSeatAtomically(created.id(), ticketId);
        assertThat(firstSeat.ticketCategoryId()).isEqualTo(ticketId);

        assertThatThrownBy(() -> eventService.reserveSeatAtomically(created.id(), ticketId))
                .isInstanceOf(ResponseStatusException.class);
    }
}
