package com.eventsphere.event.service;

import com.eventsphere.common.security.AuthenticatedPrincipal;
import com.eventsphere.common.util.SecuritySanitizer;
import com.eventsphere.event.dto.EventDtos.*;
import com.eventsphere.event.entity.*;
import com.eventsphere.event.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.stream.Collectors;
import java.util.*;

@Service
public class EventManagementService {

    private final EventRepository eventRepository;
    private final EventLandingConfigRepository landingConfigRepository;
    private final FormFieldRepository formFieldRepository;
    private final TicketCategoryRepository ticketCategoryRepository;
    private final EventReportRepository eventReportRepository;
    private final ObjectMapper objectMapper;

    public EventManagementService(
            EventRepository eventRepository,
            EventLandingConfigRepository landingConfigRepository,
            FormFieldRepository formFieldRepository,
            TicketCategoryRepository ticketCategoryRepository,
            EventReportRepository eventReportRepository,
            ObjectMapper objectMapper
    ) {
        this.eventRepository = eventRepository;
        this.landingConfigRepository = landingConfigRepository;
        this.formFieldRepository = formFieldRepository;
        this.ticketCategoryRepository = ticketCategoryRepository;
        this.eventReportRepository = eventReportRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public EventDetailResponse createEvent(
            AuthenticatedPrincipal principal,
            String organizationName,
            CreateOrUpdateEventRequest req
    ) {
        validateEventTiming(req);
        validateUrls(req);

        EventEntity event = new EventEntity();
        event.setOrganizationId(principal.orgId());
        event.setOrganizationName(organizationName != null && !organizationName.isBlank() ? organizationName : principal.email());
        event.setTitle(req.title().trim());
        event.setSlug(generateUniqueSlug(req.slug() != null && !req.slug().isBlank() ? req.slug() : req.title(), null));
        event.setDescription(req.description().trim());
        event.setCategory(req.category().trim());
        event.setEventDate(req.eventDate());
        event.setStartTime(req.startTime());
        event.setEndTime(req.endTime());
        event.setMode(req.mode());
        event.setVenueLocation(req.venueLocation().trim());
        event.setOrganizerName(req.organizerName().trim());
        event.setContactEmail(req.contactEmail().trim());
        event.setContactPhone(req.contactPhone() == null ? null : req.contactPhone().trim());
        event.setBannerUrl(cleanNullableUrl(req.bannerUrl()));
        event.setLogoUrl(cleanNullableUrl(req.logoUrl()));
        event.setGalleryUrlsJson(writeJson(req.galleryUrls() == null ? List.of() : req.galleryUrls()));
        event.setPromoVideoUrl(cleanNullableUrl(req.promoVideoUrl()));
        event.setMaxRegistrations(req.maxRegistrations());
        event.setRegistrationStart(req.registrationStart());
        event.setRegistrationEnd(req.registrationEnd());
        event.setStatus(EventStatus.DRAFT);
        event.setOrgActive(true);

        EventEntity saved = eventRepository.save(event);

        // Initialize default landing page config, registration form fields, and ticket category
        EventLandingConfig landing = createDefaultLandingConfig(saved);
        landingConfigRepository.save(landing);

        List<FormFieldEntity> defaultFields = createDefaultFormFields(saved.getId());
        formFieldRepository.saveAll(defaultFields);

        TicketCategoryEntity defaultTicket = new TicketCategoryEntity();
        defaultTicket.setEventId(saved.getId());
        defaultTicket.setName("General Admission");
        defaultTicket.setDescription("Standard complimentary pass for attendees");
        defaultTicket.setCapacity(req.maxRegistrations() != null ? req.maxRegistrations() : 200);
        defaultTicket.setSortOrder(0);
        defaultTicket.setActive(true);
        ticketCategoryRepository.save(defaultTicket);

        return toDetailResponse(saved);
    }

    @Transactional(readOnly = true)
    public OrgDashboardResponse getOrganizationDashboard(AuthenticatedPrincipal principal) {
        List<EventEntity> events = eventRepository.findByOrganizationIdOrderByEventDateAscCreatedAtDesc(principal.orgId());
        LocalDate today = LocalDate.now();

        long activeEvents = events.stream()
                .filter(e -> e.getStatus() == EventStatus.PUBLISHED)
                .count();
        long totalRegs = events.stream()
                .mapToLong(EventEntity::getTotalRegistrations)
                .sum();

        Map<Long, List<TicketCategoryEntity>> categories = categoriesByEvent(events);
        List<EventSummaryResponse> upcoming = events.stream()
                .filter(e -> !e.getEventDate().isBefore(today))
                .map(e -> toSummaryResponse(e, categories.getOrDefault(e.getId(), List.of())))
                .toList();

        List<EventSummaryResponse> past = events.stream()
                .filter(e -> e.getEventDate().isBefore(today))
                .sorted(Comparator.comparing(EventEntity::getEventDate).reversed())
                .map(e -> toSummaryResponse(e, categories.getOrDefault(e.getId(), List.of())))
                .toList();

        return new OrgDashboardResponse(events.size(), activeEvents, totalRegs, upcoming, past);
    }

    @Transactional(readOnly = true)
    public EventDetailResponse getEventForOwner(AuthenticatedPrincipal principal, Long eventId) {
        EventEntity event = requireOwner(principal, eventId);
        return toDetailResponse(event);
    }

    @Transactional
    public EventDetailResponse updateEventDetails(
            AuthenticatedPrincipal principal,
            Long eventId,
            CreateOrUpdateEventRequest req
    ) {
        EventEntity event = requireOwner(principal, eventId);
        validateEventTiming(req);
        validateUrls(req);

        event.setTitle(req.title().trim());
        if (req.slug() != null && !req.slug().isBlank()) {
            event.setSlug(generateUniqueSlug(req.slug(), event.getId()));
        }
        event.setDescription(req.description().trim());
        event.setCategory(req.category().trim());
        event.setEventDate(req.eventDate());
        event.setStartTime(req.startTime());
        event.setEndTime(req.endTime());
        event.setMode(req.mode());
        event.setVenueLocation(req.venueLocation().trim());
        event.setOrganizerName(req.organizerName().trim());
        event.setContactEmail(req.contactEmail().trim());
        event.setContactPhone(req.contactPhone() == null ? null : req.contactPhone().trim());
        event.setBannerUrl(cleanNullableUrl(req.bannerUrl()));
        event.setLogoUrl(cleanNullableUrl(req.logoUrl()));
        event.setGalleryUrlsJson(writeJson(req.galleryUrls() == null ? List.of() : req.galleryUrls()));
        event.setPromoVideoUrl(cleanNullableUrl(req.promoVideoUrl()));
        if (req.maxRegistrations() != null && req.maxRegistrations() < event.getTotalRegistrations()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Maximum registrations cannot be less than current registrations (" + event.getTotalRegistrations() + ")");
        }
        event.setMaxRegistrations(req.maxRegistrations());
        event.setRegistrationStart(req.registrationStart());
        event.setRegistrationEnd(req.registrationEnd());

        return toDetailResponse(eventRepository.save(event));
    }

    @Transactional
    public LandingConfigDto updateLandingConfig(
            AuthenticatedPrincipal principal,
            Long eventId,
            LandingConfigDto dto
    ) {
        EventEntity event = requireOwner(principal, eventId);
        if (!SecuritySanitizer.isSafeHttpOrRelativeUrl(dto.customBannerUrl())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid banner URL");
        }
        EventLandingConfig config = landingConfigRepository.findByEventId(event.getId())
                .orElseGet(() -> {
                    EventLandingConfig c = new EventLandingConfig();
                    c.setEventId(event.getId());
                    return c;
                });

        config.setTemplateId(dto.templateId());
        config.setHeroTitle(dto.heroTitle().trim());
        config.setHeroSubtitle(dto.heroSubtitle() == null ? "" : dto.heroSubtitle().trim());
        config.setHeroDescription(dto.heroDescription() == null ? "" : dto.heroDescription().trim());
        config.setHighlightsJson(writeJson(dto.highlights() == null ? List.of() : dto.highlights()));
        config.setPrimaryColor(dto.primaryColor());
        config.setAccentColor(dto.accentColor());
        config.setBackgroundColor(dto.backgroundColor());
        config.setTextColor(dto.textColor());
        config.setFontFamily(dto.fontFamily());
        config.setCustomBannerUrl(cleanNullableUrl(dto.customBannerUrl()));
        config.setSectionsJson(writeJson(dto.sections() == null ? List.of() : dto.sections()));

        return toLandingDto(landingConfigRepository.save(config));
    }

    @Transactional
    public List<FormFieldDto> updateFormFields(
            AuthenticatedPrincipal principal,
            Long eventId,
            List<FormFieldDto> fields
    ) {
        EventEntity event = requireOwner(principal, eventId);
        if (fields == null || fields.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one registration form field is required");
        }

        Set<String> keys = new HashSet<>();
        formFieldRepository.deleteByEventId(event.getId());
        formFieldRepository.flush();

        List<FormFieldEntity> entities = new ArrayList<>();
        for (int i = 0; i < fields.size(); i++) {
            FormFieldDto dto = fields.get(i);
            String key = SecuritySanitizer.slugify(dto.fieldKey()).replace("-", "_");
            if (!keys.add(key)) {
                key = key + "_" + (i + 1);
                keys.add(key);
            }
            if ((dto.fieldType() == FieldType.DROPDOWN || dto.fieldType() == FieldType.RADIO || dto.fieldType() == FieldType.CHECKBOX)
                    && (dto.options() == null || dto.options().isEmpty())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Field '" + dto.label() + "' requires at least one option");
            }

            FormFieldEntity entity = new FormFieldEntity();
            entity.setEventId(event.getId());
            entity.setFieldKey(key);
            entity.setLabel(dto.label().trim());
            entity.setFieldType(dto.fieldType());
            entity.setRequired(dto.required());
            entity.setPlaceholder(dto.placeholder() == null ? "" : dto.placeholder().trim());
            entity.setOptionsJson(writeJson(dto.options() == null ? List.of() : dto.options()));
            entity.setValidationRulesJson(writeJson(dto.validationRules() == null ? Map.of() : dto.validationRules()));
            entity.setSortOrder(i);
            entities.add(entity);
        }

        return formFieldRepository.saveAll(entities).stream().map(this::toFormFieldDto).toList();
    }

    @Transactional
    public List<TicketCategoryDto> updateTicketCategories(
            AuthenticatedPrincipal principal,
            Long eventId,
            List<TicketCategoryDto> categories
    ) {
        EventEntity event = requireOwner(principal, eventId);
        if (categories == null || categories.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one ticket category is required");
        }

        Map<Long, TicketCategoryEntity> existingById = new HashMap<>();
        for (TicketCategoryEntity existing : ticketCategoryRepository.findByEventIdOrderBySortOrderAscIdAsc(event.getId())) {
            existingById.put(existing.getId(), existing);
        }

        Set<Long> retainedIds = new HashSet<>();
        List<TicketCategoryEntity> toSave = new ArrayList<>();
        for (int i = 0; i < categories.size(); i++) {
            TicketCategoryDto dto = categories.get(i);
            TicketCategoryEntity entity;
            if (dto.id() != null && existingById.containsKey(dto.id())) {
                entity = existingById.get(dto.id());
                retainedIds.add(dto.id());
                if (dto.capacity() < entity.getRegisteredCount()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Capacity for '" + dto.name() + "' cannot be below existing registrations (" + entity.getRegisteredCount() + ")");
                }
            } else {
                entity = new TicketCategoryEntity();
                entity.setEventId(event.getId());
                entity.setRegisteredCount(0);
            }
            entity.setName(dto.name().trim());
            entity.setDescription(dto.description() == null ? "" : dto.description().trim());
            entity.setCapacity(dto.capacity());
            entity.setSortOrder(i);
            entity.setActive(dto.active());
            toSave.add(entity);
        }

        for (TicketCategoryEntity existing : existingById.values()) {
            if (!retainedIds.contains(existing.getId())) {
                if (existing.getRegisteredCount() > 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Cannot remove ticket category '" + existing.getName() + "' because participants have already registered for it");
                }
                ticketCategoryRepository.delete(existing);
            }
        }

        return ticketCategoryRepository.saveAll(toSave).stream().map(this::toTicketDto).toList();
    }

    @Transactional
    public EventDetailResponse updateStatus(
            AuthenticatedPrincipal principal,
            Long eventId,
            EventStatus newStatus
    ) {
        EventEntity event = requireOwner(principal, eventId);
        if (event.getStatus() == EventStatus.TAKEN_DOWN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "This event was taken down by platform administration and cannot be republished");
        }
        if (newStatus == EventStatus.TAKEN_DOWN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only platform admins can mark events as taken down");
        }
        if (newStatus == EventStatus.PUBLISHED) {
            List<TicketCategoryEntity> cats = ticketCategoryRepository.findByEventIdOrderBySortOrderAscIdAsc(event.getId());
            if (cats.isEmpty() || cats.stream().noneMatch(TicketCategoryEntity::isActive)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Add at least one active ticket category before publishing");
            }
        }
        event.setStatus(newStatus);
        return toDetailResponse(eventRepository.save(event));
    }

    @Transactional
    public void deleteEvent(AuthenticatedPrincipal principal, Long eventId) {
        EventEntity event = requireOwner(principal, eventId);
        landingConfigRepository.deleteByEventId(event.getId());
        formFieldRepository.deleteByEventId(event.getId());
        ticketCategoryRepository.deleteByEventId(event.getId());
        eventReportRepository.deleteByEventId(event.getId());
        eventRepository.delete(event);
    }

    // --- Public Endpoints ---

    @Transactional(readOnly = true)
    public Page<EventSummaryResponse> listPublicEvents(String search, String category, Pageable pageable) {
        String s = (search == null || search.isBlank()) ? null : search.trim();
        String c = (category == null || category.isBlank() || "All".equalsIgnoreCase(category)) ? null : category.trim();
        return toSummaryPage(eventRepository.findPublicEvents(s, c, pageable));
    }

    @Transactional(readOnly = true)
    public EventDetailResponse getPublicEventBySlug(String slug) {
        EventEntity event = eventRepository.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        if (!event.isOrgActive() || (event.getStatus() != EventStatus.PUBLISHED && event.getStatus() != EventStatus.REGISTRATIONS_CLOSED)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "This event is not publicly available");
        }
        return toDetailResponse(event);
    }

    @Transactional
    public void reportEvent(String slug, ReportEventRequest req) {
        EventEntity event = eventRepository.findBySlug(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        EventReportEntity report = new EventReportEntity();
        report.setEventId(event.getId());
        report.setEventTitle(event.getTitle());
        report.setReporterEmail(req.reporterEmail().trim().toLowerCase());
        report.setReason(req.reason().trim());
        report.setStatus("OPEN");
        eventReportRepository.save(report);
    }

    // --- Internal Service-to-Service Capacity & Validation Handshake ---

    @Transactional
    public ReserveSeatResponse reserveSeatAtomically(Long eventId, Long ticketCategoryId) {
        EventEntity event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));

        if (!event.isOrgActive()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Event organization is inactive");
        }
        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Registrations are currently closed for this event");
        }

        Instant now = Instant.now();
        if (now.isBefore(event.getRegistrationStart())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Registrations have not opened yet");
        }
        if (now.isAfter(event.getRegistrationEnd())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Registration deadline has passed");
        }

        TicketCategoryEntity category = ticketCategoryRepository.findById(ticketCategoryId)
                .filter(c -> c.getEventId().equals(eventId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid ticket category"));

        if (!category.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Selected ticket category is inactive");
        }

        int reservedCategory = ticketCategoryRepository.tryReserveSeat(ticketCategoryId, eventId);
        if (reservedCategory == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No remaining seats in '" + category.getName() + "'");
        }

        int reservedEvent = eventRepository.tryIncrementRegistrationCount(eventId);
        if (reservedEvent == 0) {
            // Rollback category reservation inside transaction
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Maximum event registration capacity reached");
        }

        List<FormFieldDto> fields = formFieldRepository.findByEventIdOrderBySortOrderAscIdAsc(eventId)
                .stream().map(this::toFormFieldDto).toList();

        return new ReserveSeatResponse(
                event.getId(),
                event.getOrganizationId(),
                event.getOrganizationName(),
                event.getTitle(),
                event.getSlug(),
                event.getEventDate(),
                event.getStartTime(),
                event.getEndTime(),
                event.getMode(),
                event.getVenueLocation(),
                category.getId(),
                category.getName(),
                fields
        );
    }

    @Transactional
    public void releaseSeat(Long eventId, Long ticketCategoryId) {
        if (ticketCategoryRepository.releaseSeat(ticketCategoryId, eventId) > 0) {
            eventRepository.decrementRegistrationCount(eventId);
        }
    }

    @Transactional(readOnly = true)
    public EventDetailResponse getInternalEventSummary(Long eventId) {
        EventEntity event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        return toDetailResponse(event);
    }

    // --- Admin Panel Endpoints ---

    @Transactional(readOnly = true)
    public Page<EventSummaryResponse> listAllEventsForAdmin(String search, Pageable pageable) {
        String s = (search == null || search.isBlank()) ? null : search.trim();
        return toSummaryPage(eventRepository.searchAllForAdmin(s, pageable));
    }

    @Transactional(readOnly = true)
    public List<EventReportEntity> listReportsForAdmin() {
        return eventReportRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public EventSummaryResponse adminTakedownEvent(Long eventId, TakedownRequest request) {
        EventEntity event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        if (request.takenDown()) {
            event.setStatus(EventStatus.TAKEN_DOWN);
            event.setTakedownReason(request.reason() != null && !request.reason().isBlank()
                    ? request.reason().trim()
                    : "Removed by platform administrator for policy violation");
        } else {
            event.setStatus(EventStatus.DRAFT);
            event.setTakedownReason(null);
        }
        return toSummaryResponse(eventRepository.save(event));
    }

    // --- Helpers ---

    private EventEntity requireOwner(AuthenticatedPrincipal principal, Long eventId) {
        EventEntity event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        if (!principal.isPlatformAdmin() && !event.getOrganizationId().equals(principal.orgId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only access or manage your own events");
        }
        return event;
    }

    private void validateEventTiming(CreateOrUpdateEventRequest req) {
        if (!req.endTime().isAfter(req.startTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Event end time must be after start time");
        }
        if (!req.registrationEnd().isAfter(req.registrationStart())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Registration end date must be after start date");
        }
    }

    private void validateUrls(CreateOrUpdateEventRequest req) {
        if (!SecuritySanitizer.isSafeHttpOrRelativeUrl(req.bannerUrl())
                || !SecuritySanitizer.isSafeHttpOrRelativeUrl(req.logoUrl())
                || !SecuritySanitizer.isSafeHttpOrRelativeUrl(req.promoVideoUrl())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid media or video URL");
        }
        if (req.galleryUrls() != null) {
            for (String url : req.galleryUrls()) {
                if (!SecuritySanitizer.isSafeHttpOrRelativeUrl(url)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid gallery image URL");
                }
            }
        }
    }

    private String cleanNullableUrl(String url) {
        return (url == null || url.isBlank()) ? null : url.trim();
    }

    private String generateUniqueSlug(String raw, Long excludeEventId) {
        String base = SecuritySanitizer.slugify(raw);
        String candidate = base;
        int counter = 1;
        while (excludeEventId == null ? eventRepository.existsBySlug(candidate) : eventRepository.existsBySlugAndIdNot(candidate, excludeEventId)) {
            candidate = base + "-" + counter++;
        }
        return candidate;
    }

    private RegistrationAvailability computeAvailability(EventEntity event, List<TicketCategoryEntity> categories) {
        if (!event.isOrgActive()) {
            return new RegistrationAvailability(false, "Organization is currently inactive");
        }
        if (event.getStatus() == EventStatus.DRAFT) {
            return new RegistrationAvailability(false, "Event is not published yet");
        }
        if (event.getStatus() == EventStatus.REGISTRATIONS_CLOSED) {
            return new RegistrationAvailability(false, "Registrations have been closed by the organizer");
        }
        if (event.getStatus() == EventStatus.CANCELLED) {
            return new RegistrationAvailability(false, "This event has been cancelled");
        }
        if (event.getStatus() == EventStatus.TAKEN_DOWN) {
            return new RegistrationAvailability(false, "This event is unavailable");
        }
        Instant now = Instant.now();
        if (now.isBefore(event.getRegistrationStart())) {
            return new RegistrationAvailability(false, "Registrations open soon");
        }
        if (now.isAfter(event.getRegistrationEnd())) {
            return new RegistrationAvailability(false, "Registration deadline has passed");
        }
        if (event.getMaxRegistrations() != null && event.getTotalRegistrations() >= event.getMaxRegistrations()) {
            return new RegistrationAvailability(false, "Event has reached maximum registration capacity");
        }
        boolean anySeats = categories.stream().anyMatch(c -> c.isActive() && c.getRemainingSeats() > 0);
        if (!anySeats) {
            return new RegistrationAvailability(false, "All ticket categories are sold out");
        }
        return new RegistrationAvailability(true, null);
    }

    private record RegistrationAvailability(boolean open, String reason) {
    }

    /** Loads ticket categories for all listed events in one query instead of one query per event. */
    private Map<Long, List<TicketCategoryEntity>> categoriesByEvent(List<EventEntity> events) {
        if (events.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = events.stream().map(EventEntity::getId).toList();
        return ticketCategoryRepository.findByEventIdInOrderBySortOrderAscIdAsc(ids).stream()
                .collect(Collectors.groupingBy(TicketCategoryEntity::getEventId));
    }

    private Page<EventSummaryResponse> toSummaryPage(Page<EventEntity> page) {
        Map<Long, List<TicketCategoryEntity>> categories = categoriesByEvent(page.getContent());
        return page.map(e -> toSummaryResponse(e, categories.getOrDefault(e.getId(), List.of())));
    }

    private EventSummaryResponse toSummaryResponse(EventEntity e) {
        return toSummaryResponse(e, ticketCategoryRepository.findByEventIdOrderBySortOrderAscIdAsc(e.getId()));
    }

    private EventSummaryResponse toSummaryResponse(EventEntity e, List<TicketCategoryEntity> cats) {
        RegistrationAvailability availability = computeAvailability(e, cats);
        return new EventSummaryResponse(
                e.getId(), e.getOrganizationId(), e.getOrganizationName(), e.getTitle(), e.getSlug(),
                e.getDescription(), e.getCategory(), e.getEventDate(), e.getStartTime(), e.getEndTime(),
                e.getMode(), e.getVenueLocation(), e.getBannerUrl(), e.getLogoUrl(), e.getMaxRegistrations(),
                e.getTotalRegistrations(), e.getRegistrationStart(), e.getRegistrationEnd(), e.getStatus(),
                e.isOrgActive(), availability.open(), availability.reason(), e.getCreatedAt()
        );
    }

    private EventDetailResponse toDetailResponse(EventEntity e) {
        EventLandingConfig landing = landingConfigRepository.findByEventId(e.getId())
                .orElseGet(() -> createDefaultLandingConfig(e));
        List<FormFieldEntity> fields = formFieldRepository.findByEventIdOrderBySortOrderAscIdAsc(e.getId());
        List<TicketCategoryEntity> cats = ticketCategoryRepository.findByEventIdOrderBySortOrderAscIdAsc(e.getId());
        RegistrationAvailability availability = computeAvailability(e, cats);

        return new EventDetailResponse(
                e.getId(), e.getOrganizationId(), e.getOrganizationName(), e.getTitle(), e.getSlug(),
                e.getDescription(), e.getCategory(), e.getEventDate(), e.getStartTime(), e.getEndTime(),
                e.getMode(), e.getVenueLocation(), e.getOrganizerName(), e.getContactEmail(), e.getContactPhone(),
                e.getBannerUrl(), e.getLogoUrl(), readStringList(e.getGalleryUrlsJson()), e.getPromoVideoUrl(),
                e.getMaxRegistrations(), e.getTotalRegistrations(), e.getRegistrationStart(), e.getRegistrationEnd(),
                e.getStatus(), e.getTakedownReason(), e.isOrgActive(), availability.open(), availability.reason(),
                toLandingDto(landing),
                fields.stream().map(this::toFormFieldDto).toList(),
                cats.stream().map(this::toTicketDto).toList(),
                e.getCreatedAt(), e.getUpdatedAt()
        );
    }

    private LandingConfigDto toLandingDto(EventLandingConfig c) {
        return new LandingConfigDto(
                c.getTemplateId(), c.getHeroTitle(), c.getHeroSubtitle(), c.getHeroDescription(),
                readStringList(c.getHighlightsJson()), c.getPrimaryColor(), c.getAccentColor(),
                c.getBackgroundColor(), c.getTextColor(), c.getFontFamily(), c.getCustomBannerUrl(),
                readSections(c.getSectionsJson())
        );
    }

    private FormFieldDto toFormFieldDto(FormFieldEntity f) {
        return new FormFieldDto(
                f.getId(), f.getFieldKey(), f.getLabel(), f.getFieldType(), f.isRequired(),
                f.getPlaceholder(), readStringList(f.getOptionsJson()),
                readMap(f.getValidationRulesJson()), f.getSortOrder()
        );
    }

    private TicketCategoryDto toTicketDto(TicketCategoryEntity t) {
        return new TicketCategoryDto(
                t.getId(), t.getName(), t.getDescription(), t.getCapacity(),
                t.getRegisteredCount(), t.getRemainingSeats(), t.getSortOrder(), t.isActive()
        );
    }

    private EventLandingConfig createDefaultLandingConfig(EventEntity event) {
        EventLandingConfig config = new EventLandingConfig();
        config.setEventId(event.getId());
        config.setTemplateId("modern-summit");
        config.setHeroTitle(event.getTitle());
        config.setHeroSubtitle("Hosted by " + event.getOrganizationName());
        config.setHeroDescription(event.getDescription());
        config.setHighlightsJson(writeJson(List.of(
                "Complimentary free registration",
                "Expert-led sessions and networking",
                "Instant digital pass with QR code"
        )));
        config.setPrimaryColor("#4f46e5");
        config.setAccentColor("#06b6d4");
        config.setBackgroundColor("#ffffff");
        config.setTextColor("#0f172a");
        config.setFontFamily("Inter");
        config.setCustomBannerUrl(event.getBannerUrl());

        List<LandingSectionDto> sections = List.of(
                new LandingSectionDto("sec-about", "ABOUT", "About the Event", true, 0,
                        Map.of("body", event.getDescription())),
                new LandingSectionDto("sec-schedule", "SCHEDULE", "Event Schedule", true, 1,
                        Map.of("items", List.of(
                                Map.of("time", event.getStartTime().toString(), "title", "Opening & Check-In", "speaker", event.getOrganizerName(), "description", "Welcome remarks and badge verification")
                        ))),
                new LandingSectionDto("sec-speakers", "SPEAKERS", "Speakers & Guests", true, 2,
                        Map.of("items", List.of())),
                new LandingSectionDto("sec-sponsors", "SPONSORS", "Our Sponsors", false, 3,
                        Map.of("items", List.of())),
                new LandingSectionDto("sec-venue", "VENUE", "Venue & Access Details", true, 4,
                        Map.of("location", event.getVenueLocation(), "mode", event.getMode().name(), "instructions", "Arrive 15 minutes prior to start time.")),
                new LandingSectionDto("sec-faqs", "FAQS", "Frequently Asked Questions", true, 5,
                        Map.of("items", List.of(
                                Map.of("question", "Is registration completely free?", "answer", "Yes! All ticket categories for this event are 100% free.")
                        ))),
                new LandingSectionDto("sec-contact", "CONTACT", "Contact Information", true, 6,
                        Map.of("email", event.getContactEmail(), "phone", event.getContactPhone() == null ? "" : event.getContactPhone(), "organizer", event.getOrganizerName()))
        );
        config.setSectionsJson(writeJson(sections));
        return config;
    }

    private List<FormFieldEntity> createDefaultFormFields(Long eventId) {
        return List.of(
                buildField(eventId, "full_name", "Full Name", FieldType.SHORT_TEXT, true, "Enter your full name", 0),
                buildField(eventId, "email", "Email Address", FieldType.EMAIL, true, "you@example.com", 1),
                buildField(eventId, "phone", "Phone Number", FieldType.PHONE, true, "+91 98765 43210", 2)
        );
    }

    private FormFieldEntity buildField(Long eventId, String key, String label, FieldType type, boolean required, String placeholder, int order) {
        FormFieldEntity f = new FormFieldEntity();
        f.setEventId(eventId);
        f.setFieldKey(key);
        f.setLabel(label);
        f.setFieldType(type);
        f.setRequired(required);
        f.setPlaceholder(placeholder);
        f.setOptionsJson("[]");
        f.setValidationRulesJson("{}");
        f.setSortOrder(order);
        return f;
    }

    private String writeJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<String> readStringList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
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

    private List<LandingSectionDto> readSections(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
