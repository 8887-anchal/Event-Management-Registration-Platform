package com.eventsphere.event.service;

import com.eventsphere.event.entity.*;
import com.eventsphere.event.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/**
 * Seeds a showcase published event ("TechFest Global Summit 2027") for the demo organization (orgId=2).
 */
@Component
public class EventDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(EventDataInitializer.class);

    private final EventRepository eventRepository;
    private final EventLandingConfigRepository landingConfigRepository;
    private final FormFieldRepository formFieldRepository;
    private final TicketCategoryRepository ticketCategoryRepository;
    private final ObjectMapper objectMapper;

    public EventDataInitializer(
            EventRepository eventRepository,
            EventLandingConfigRepository landingConfigRepository,
            FormFieldRepository formFieldRepository,
            TicketCategoryRepository ticketCategoryRepository,
            ObjectMapper objectMapper
    ) {
        this.eventRepository = eventRepository;
        this.landingConfigRepository = landingConfigRepository;
        this.formFieldRepository = formFieldRepository;
        this.ticketCategoryRepository = ticketCategoryRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public void run(String... args) throws Exception {
        if (eventRepository.count() > 0) {
            return;
        }

        EventEntity summit = new EventEntity();
        summit.setOrganizationId(2L);
        summit.setOrganizationName("TechSpark Innovation Collective");
        summit.setTitle("TechFest Global Summit 2027");
        summit.setSlug("techfest-2027");
        summit.setDescription("Join 500+ builders, engineers, and product leaders for a full-day summit exploring distributed systems, applied AI, and modern cloud architecture.");
        summit.setCategory("Technology & Engineering");
        summit.setEventDate(LocalDate.now().plusDays(45));
        summit.setStartTime(LocalTime.of(9, 30));
        summit.setEndTime(LocalTime.of(17, 30));
        summit.setMode(EventMode.HYBRID);
        summit.setVenueLocation("Bengaluru Convention Center, Hall B + Live Stream");
        summit.setOrganizerName("TechSpark Innovation Collective");
        summit.setContactEmail("events@techspark.org");
        summit.setContactPhone("+91-9876543210");
        summit.setMaxRegistrations(300);
        summit.setRegistrationStart(Instant.now().minus(1, ChronoUnit.DAYS));
        summit.setRegistrationEnd(Instant.now().plus(40, ChronoUnit.DAYS));
        summit.setStatus(EventStatus.PUBLISHED);
        summit.setOrgActive(true);
        summit = eventRepository.save(summit);

        EventLandingConfig landing = new EventLandingConfig();
        landing.setEventId(summit.getId());
        landing.setTemplateId("modern-summit");
        landing.setHeroTitle("TechFest Global Summit 2027");
        landing.setHeroSubtitle("Where Distributed Systems Meet Applied AI");
        landing.setHeroDescription(summit.getDescription());
        landing.setHighlightsJson(objectMapper.writeValueAsString(List.of(
                "12+ technical deep-dive talks from principal engineers",
                "Hands-on Kafka & microservices architecture clinics",
                "Free entry passes with instant QR digital badges",
                "Live networking lounge & career mentorship booths"
        )));
        landing.setPrimaryColor("#4f46e5");
        landing.setAccentColor("#06b6d4");
        landing.setBackgroundColor("#ffffff");
        landing.setTextColor("#0f172a");
        landing.setFontFamily("Inter");
        landing.setSectionsJson(objectMapper.writeValueAsString(List.of(
                Map.of("id", "sec-about", "type", "ABOUT", "title", "About the Summit", "visible", true, "orderIndex", 0,
                        "content", Map.of("body", "TechFest Global Summit 2027 brings together developers, cloud architects, and university innovators for an unforgettable day of live demos, architectural case studies, and community networking.")),
                Map.of("id", "sec-schedule", "type", "SCHEDULE", "title", "Event Schedule", "visible", true, "orderIndex", 1,
                        "content", Map.of("items", List.of(
                                Map.of("time", "09:30 AM", "title", "Registration & Badge Scan", "speaker", "Welcome Desk", "description", "Coffee, breakfast, and QR ticket check-in."),
                                Map.of("time", "10:15 AM", "title", "Keynote: Scaling Event-Driven Microservices", "speaker", "Aarav Mehta", "description", "Patterns for reliable Kafka pipelines and zero-downtime deploys."),
                                Map.of("time", "01:30 PM", "title", "Workshop: Full-Stack React & Spring Security", "speaker", "Priya Nair", "description", "Building multi-tenant SaaS platforms safely from scratch.")
                        ))),
                Map.of("id", "sec-speakers", "type", "SPEAKERS", "title", "Featured Speakers", "visible", true, "orderIndex", 2,
                        "content", Map.of("items", List.of(
                                Map.of("name", "Aarav Mehta", "role", "Principal Architect, CloudScale", "bio", "12+ years building high-throughput Java & Kafka platforms."),
                                Map.of("name", "Priya Nair", "role", "Staff Frontend Engineer, DevCraft", "bio", "Specialist in design systems, accessibility, and React performance.")
                        ))),
                Map.of("id", "sec-sponsors", "type", "SPONSORS", "title", "Community Sponsors", "visible", true, "orderIndex", 3,
                        "content", Map.of("items", List.of(
                                Map.of("name", "CloudScale", "tier", "Platinum", "website", "https://example.com"),
                                Map.of("name", "DevCraft Labs", "tier", "Gold", "website", "https://example.com")
                        ))),
                Map.of("id", "sec-venue", "type", "VENUE", "title", "Venue & Access", "visible", true, "orderIndex", 4,
                        "content", Map.of("location", summit.getVenueLocation(), "mode", "HYBRID", "instructions", "Bring your QR confirmation pass for express check-in. Remote attendees receive the stream link 24 hours prior.")),
                Map.of("id", "sec-faqs", "type", "FAQS", "title", "Frequently Asked Questions", "visible", true, "orderIndex", 5,
                        "content", Map.of("items", List.of(
                                Map.of("question", "Are all ticket tiers really free?", "answer", "Yes! General, Student, and VIP passes are 100% complimentary."),
                                Map.of("question", "Will I receive a downloadable pass?", "answer", "Immediately after registering, you will get a confirmation email and a downloadable QR code ticket.")
                        ))),
                Map.of("id", "sec-contact", "type", "CONTACT", "title", "Contact Organizers", "visible", true, "orderIndex", 6,
                        "content", Map.of("email", "events@techspark.org", "phone", "+91-9876543210", "organizer", "TechSpark Innovation Collective"))
        )));
        landingConfigRepository.save(landing);

        formFieldRepository.saveAll(List.of(
                seedField(summit.getId(), "full_name", "Full Name", FieldType.SHORT_TEXT, true, "Jane Doe", List.of(), Map.of("minLength", 2, "maxLength", 100), 0),
                seedField(summit.getId(), "email", "Email Address", FieldType.EMAIL, true, "jane@company.com", List.of(), Map.of(), 1),
                seedField(summit.getId(), "phone", "Phone Number", FieldType.PHONE, true, "+91 98765 43210", List.of(), Map.of(), 2),
                seedField(summit.getId(), "organization_college", "College / Company", FieldType.SHORT_TEXT, true, "MIT / Acme Corp", List.of(), Map.of(), 3),
                seedField(summit.getId(), "preferred_track", "Preferred Track", FieldType.DROPDOWN, true, "Select track", List.of("Backend & Kafka", "Frontend & UX", "Applied AI", "Cloud & DevOps"), Map.of(), 4),
                seedField(summit.getId(), "attendance_mode", "Attending Via", FieldType.RADIO, true, "", List.of("In-Person", "Live Stream"), Map.of(), 5)
        ));

        ticketCategoryRepository.saveAll(List.of(
                seedTicket(summit.getId(), "General Pass", "Full access to all main stage talks and expo booths", 150, 0),
                seedTicket(summit.getId(), "Student Pass", "Complimentary pass for university students with mentorship lounge access", 100, 1),
                seedTicket(summit.getId(), "VIP Speaker Lounge", "Front-row seating + speaker Q&A networking mixer", 50, 2)
        ));

        log.info("Seeded showcase event: /event/{}", summit.getSlug());
    }

    private FormFieldEntity seedField(Long eventId, String key, String label, FieldType type, boolean req,
                                      String placeholder, List<String> options, Map<String, Object> rules, int order) throws Exception {
        FormFieldEntity f = new FormFieldEntity();
        f.setEventId(eventId);
        f.setFieldKey(key);
        f.setLabel(label);
        f.setFieldType(type);
        f.setRequired(req);
        f.setPlaceholder(placeholder);
        f.setOptionsJson(objectMapper.writeValueAsString(options));
        f.setValidationRulesJson(objectMapper.writeValueAsString(rules));
        f.setSortOrder(order);
        return f;
    }

    private TicketCategoryEntity seedTicket(Long eventId, String name, String desc, int cap, int order) {
        TicketCategoryEntity t = new TicketCategoryEntity();
        t.setEventId(eventId);
        t.setName(name);
        t.setDescription(desc);
        t.setCapacity(cap);
        t.setSortOrder(order);
        t.setActive(true);
        return t;
    }
}
