package com.eventsphere.registration.service;

import com.eventsphere.common.events.KafkaTopics;
import com.eventsphere.common.events.RegistrationConfirmedEvent;
import com.eventsphere.common.security.AuthenticatedPrincipal;
import com.eventsphere.common.util.SecuritySanitizer;
import com.eventsphere.registration.dto.RegistrationDtos.*;
import com.eventsphere.registration.entity.RegistrationEntity;
import com.eventsphere.registration.repository.RegistrationRepository;
import com.eventsphere.registration.service.DynamicFormValidator.ValidatedParticipant;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

@Service
public class RegistrationService {

    private static final Logger log = LoggerFactory.getLogger(RegistrationService.class);
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final RegistrationRepository registrationRepository;
    private final EventServiceClient eventServiceClient;
    private final DynamicFormValidator formValidator;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String publicAppUrl;
    private final String qrSecret;

    public RegistrationService(
            RegistrationRepository registrationRepository,
            EventServiceClient eventServiceClient,
            DynamicFormValidator formValidator,
            KafkaTemplate<String, Object> kafkaTemplate,
            ObjectMapper objectMapper,
            @Value("${app.public-app-url:http://localhost:5173}") String publicAppUrl,
            @Value("${jwt.secret}") String qrSecret
    ) {
        this.registrationRepository = registrationRepository;
        this.eventServiceClient = eventServiceClient;
        this.formValidator = formValidator;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.publicAppUrl = publicAppUrl;
        this.qrSecret = qrSecret;
    }

    public RegistrationResponse registerParticipant(Long eventId, SubmitRegistrationRequest request) {
        ReservedSeatSnapshot seat = eventServiceClient.reserveSeat(eventId, request.ticketCategoryId());
        RegistrationEntity saved;
        try {
            ValidatedParticipant validated = formValidator.validateAndExtract(seat.formFields(), request.answers());
            saved = persistRegistration(seat, validated);
        } catch (RuntimeException ex) {
            // Compensate only while nothing is stored; once saved, the seat belongs to the participant.
            eventServiceClient.releaseSeat(eventId, request.ticketCategoryId());
            throw ex;
        }
        publishConfirmationEvent(seat, saved);
        return toResponse(saved);
    }

    private RegistrationEntity persistRegistration(ReservedSeatSnapshot seat, ValidatedParticipant validated) {
        String code = generateUniqueCode();
        RegistrationEntity entity = new RegistrationEntity();
        entity.setRegistrationCode(code);
        entity.setEventId(seat.eventId());
        entity.setEventSlug(seat.eventSlug());
        entity.setEventTitle(seat.eventTitle());
        entity.setEventDate(seat.eventDate());
        entity.setEventTimeRange(seat.startTime() + " - " + seat.endTime());
        entity.setVenueLocation(seat.venueLocation());
        entity.setOrganizationId(seat.organizationId());
        entity.setOrganizationName(seat.organizationName());
        entity.setTicketCategoryId(seat.ticketCategoryId());
        entity.setTicketCategoryName(seat.ticketCategoryName());
        entity.setAttendeeName(validated.attendeeName());
        entity.setAttendeeEmail(validated.attendeeEmail());
        entity.setAttendeePhone(validated.attendeePhone());
        entity.setAnswersJson(writeJson(validated.sanitizedAnswers()));
        entity.setQrPayload(buildSignedQrPayload(code, seat.eventId(), seat.ticketCategoryName()));
        return registrationRepository.save(entity);
    }

    @Transactional(readOnly = true)
    public RegistrationResponse getTicketByCode(String registrationCode) {
        RegistrationEntity entity = registrationRepository.findByRegistrationCode(registrationCode.trim().toUpperCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registration ticket not found"));
        // Anyone holding the link can read this, so leave out the phone number and form answers.
        return toResponse(entity, null, Map.of());
    }

    @Transactional(readOnly = true)
    public List<RegistrationResponse> getRecentForOrg(AuthenticatedPrincipal principal) {
        return registrationRepository.findTop10ByOrganizationIdOrderByCreatedAtDesc(principal.orgId())
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<RegistrationResponse> searchEventParticipants(
            AuthenticatedPrincipal principal,
            Long eventId,
            Long ticketCategoryId,
            LocalDate fromDate,
            LocalDate toDate,
            String search,
            Pageable pageable
    ) {
        verifyEventOwnership(principal, eventId);
        Instant from = fromDate == null ? null : fromDate.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant to = toDate == null ? null : toDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        String query = (search == null || search.isBlank()) ? null : search.trim();

        return registrationRepository.searchEventParticipants(eventId, ticketCategoryId, from, to, query, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public EventAnalyticsResponse getEventAnalytics(AuthenticatedPrincipal principal, Long eventId) {
        EventSummarySnapshot summary = verifyEventOwnership(principal, eventId);
        List<Instant> registeredAt = registrationRepository.findCreatedAtByEventId(eventId);
        long total = registeredAt.size();
        long checkedIn = registrationRepository.countByEventIdAndCheckedInTrue(eventId);

        Map<String, Long> dailyCounts = new LinkedHashMap<>();
        for (Instant createdAt : registeredAt) {
            String day = LocalDate.ofInstant(createdAt, ZoneOffset.UTC).toString();
            dailyCounts.merge(day, 1L, Long::sum);
        }
        List<DailyRegistrationPoint> timeline = dailyCounts.entrySet().stream()
                .map(e -> new DailyRegistrationPoint(e.getKey(), e.getValue()))
                .toList();

        List<TicketCategoryStat> breakdown = new ArrayList<>();
        int totalCap = 0;
        int totalRem = 0;
        if (summary.ticketCategories() != null) {
            for (TicketCategorySnapshot cat : summary.ticketCategories()) {
                totalCap += cat.capacity();
                totalRem += cat.remainingSeats();
                breakdown.add(new TicketCategoryStat(
                        cat.id(), cat.name(), cat.capacity(), cat.registeredCount(), cat.remainingSeats()
                ));
            }
        }
        if (summary.maxRegistrations() != null) {
            totalCap = Math.min(totalCap, summary.maxRegistrations());
            totalRem = Math.max(0, (int) (summary.maxRegistrations() - total));
        }

        return new EventAnalyticsResponse(
                eventId,
                total,
                totalCap,
                totalRem,
                checkedIn,
                breakdown,
                timeline
        );
    }

    @Transactional(readOnly = true)
    public String exportParticipantsCsv(
            AuthenticatedPrincipal principal,
            Long eventId,
            Long ticketCategoryId,
            LocalDate fromDate,
            LocalDate toDate,
            String search
    ) {
        EventSummarySnapshot summary = verifyEventOwnership(principal, eventId);
        Instant from = fromDate == null ? null : fromDate.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant to = toDate == null ? null : toDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        String query = (search == null || search.isBlank()) ? null : search.trim();

        List<RegistrationEntity> list = registrationRepository.findAllForExport(eventId, ticketCategoryId, from, to, query);
        List<FormFieldSchema> fields = summary.formFields() == null ? List.of() : summary.formFields();

        StringBuilder csv = new StringBuilder();
        List<String> headers = new ArrayList<>(List.of(
                "Registration ID", "Attendee Name", "Email", "Phone", "Ticket Category", "Checked In", "Registered At"
        ));
        for (FormFieldSchema f : fields) {
            headers.add(f.label());
        }
        csv.append(String.join(",", headers.stream().map(SecuritySanitizer::sanitizeCsvCell).toList())).append("\n");

        for (RegistrationEntity reg : list) {
            Map<String, Object> answers = readMap(reg.getAnswersJson());
            List<String> row = new ArrayList<>();
            row.add(SecuritySanitizer.sanitizeCsvCell(reg.getRegistrationCode()));
            row.add(SecuritySanitizer.sanitizeCsvCell(reg.getAttendeeName()));
            row.add(SecuritySanitizer.sanitizeCsvCell(reg.getAttendeeEmail()));
            row.add(SecuritySanitizer.sanitizeCsvCell(reg.getAttendeePhone() == null ? "" : reg.getAttendeePhone()));
            row.add(SecuritySanitizer.sanitizeCsvCell(reg.getTicketCategoryName()));
            row.add(SecuritySanitizer.sanitizeCsvCell(reg.isCheckedIn() ? "Yes" : "No"));
            row.add(SecuritySanitizer.sanitizeCsvCell(reg.getCreatedAt().toString()));
            for (FormFieldSchema f : fields) {
                Object val = answers.get(f.fieldKey());
                row.add(SecuritySanitizer.sanitizeCsvCell(val == null ? "" : val.toString()));
            }
            csv.append(String.join(",", row)).append("\n");
        }
        return csv.toString();
    }

    @Transactional
    public RegistrationResponse toggleCheckIn(AuthenticatedPrincipal principal, Long registrationId, boolean checkedIn) {
        RegistrationEntity reg = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registration not found"));
        if (!principal.isPlatformAdmin() && !reg.getOrganizationId().equals(principal.orgId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only manage registrations for your own events");
        }
        reg.setCheckedIn(checkedIn);
        reg.setCheckedInAt(checkedIn ? Instant.now() : null);
        return toResponse(registrationRepository.save(reg));
    }

    @Transactional(readOnly = true)
    public AdminRegistrationSummary getAdminSummary() {
        return new AdminRegistrationSummary(registrationRepository.count());
    }

    private EventSummarySnapshot verifyEventOwnership(AuthenticatedPrincipal principal, Long eventId) {
        EventSummarySnapshot summary = eventServiceClient.getEventSummary(eventId);
        if (!principal.isPlatformAdmin() && !summary.organizationId().equals(principal.orgId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only view participants for your own events");
        }
        return summary;
    }

    private void publishConfirmationEvent(ReservedSeatSnapshot seat, RegistrationEntity saved) {
        try {
            String ticketUrl = publicAppUrl + "/tickets/" + saved.getRegistrationCode();
            RegistrationConfirmedEvent event = new RegistrationConfirmedEvent(
                    UUID.randomUUID().toString(),
                    saved.getId(),
                    saved.getRegistrationCode(),
                    seat.eventId(),
                    seat.eventTitle(),
                    seat.eventSlug(),
                    seat.eventDate(),
                    seat.startTime() + " - " + seat.endTime(),
                    seat.mode(),
                    seat.venueLocation(),
                    seat.organizationId(),
                    seat.organizationName(),
                    seat.ticketCategoryName(),
                    saved.getAttendeeName(),
                    saved.getAttendeeEmail(),
                    ticketUrl,
                    Instant.now()
            );
            kafkaTemplate.send(KafkaTopics.REGISTRATION_CONFIRMED, saved.getRegistrationCode(), event);
        } catch (Exception ex) {
            log.warn("Failed to publish RegistrationConfirmedEvent for code={}: {}", saved.getRegistrationCode(), ex.getMessage());
        }
    }

    private String generateUniqueCode() {
        String year = String.valueOf(LocalDate.now(ZoneOffset.UTC).getYear());
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder("REG-").append(year).append("-");
            for (int i = 0; i < 6; i++) {
                sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            }
            String candidate = sb.toString();
            if (!registrationRepository.existsByRegistrationCode(candidate)) {
                return candidate;
            }
        }
        return "REG-" + year + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private String buildSignedQrPayload(String code, Long eventId, String ticketName) {
        String raw = code + "|" + eventId + "|" + ticketName;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(qrSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(raw.getBytes(StandardCharsets.UTF_8));
            String sig = HexFormat.of().formatHex(digest).substring(0, 16);
            return raw + "|" + sig;
        } catch (Exception e) {
            return raw;
        }
    }

    private RegistrationResponse toResponse(RegistrationEntity r) {
        return toResponse(r, r.getAttendeePhone(), readMap(r.getAnswersJson()));
    }

    private RegistrationResponse toResponse(RegistrationEntity r, String phone, Map<String, Object> answers) {
        return new RegistrationResponse(
                r.getId(), r.getRegistrationCode(), r.getEventId(), r.getEventSlug(), r.getEventTitle(),
                r.getEventDate(), r.getEventTimeRange(), r.getVenueLocation(), r.getOrganizationId(),
                r.getOrganizationName(), r.getTicketCategoryId(), r.getTicketCategoryName(),
                r.getAttendeeName(), r.getAttendeeEmail(), phone,
                answers, r.getQrPayload(), r.isCheckedIn(), r.getCheckedInAt(), r.getCreatedAt()
        );
    }

    private String writeJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }

    private Map<String, Object> readMap(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }
}
