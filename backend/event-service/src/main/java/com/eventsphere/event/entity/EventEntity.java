package com.eventsphere.event.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.DynamicUpdate;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

// Update only changed columns, so an organizer's edit cannot overwrite seat counters
// that concurrent registrations have just incremented.
@Entity
@DynamicUpdate
@Table(name = "events", indexes = {
        @Index(name = "idx_event_org", columnList = "organizationId"),
        @Index(name = "idx_event_slug", columnList = "slug", unique = true),
        @Index(name = "idx_event_status_date", columnList = "status, eventDate")
})
public class EventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long organizationId;

    @Column(nullable = false, length = 150)
    private String organizationName;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, unique = true, length = 200)
    private String slug;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(nullable = false)
    private LocalDate eventDate;

    @Column(nullable = false)
    private LocalTime startTime;

    @Column(nullable = false)
    private LocalTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EventMode mode = EventMode.OFFLINE;

    @Column(nullable = false, length = 300)
    private String venueLocation;

    @Column(nullable = false, length = 150)
    private String organizerName;

    @Column(nullable = false, length = 180)
    private String contactEmail;

    @Column(length = 30)
    private String contactPhone;

    @Column(length = 500)
    private String bannerUrl;

    @Column(length = 500)
    private String logoUrl;

    @Column(columnDefinition = "TEXT")
    private String galleryUrlsJson;

    @Column(length = 500)
    private String promoVideoUrl;

    private Integer maxRegistrations;

    @Column(nullable = false)
    private int totalRegistrations = 0;

    @Column(nullable = false)
    private Instant registrationStart;

    @Column(nullable = false)
    private Instant registrationEnd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EventStatus status = EventStatus.DRAFT;

    @Column(length = 500)
    private String takedownReason;

    @Column(nullable = false)
    private boolean orgActive = true;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getOrganizationId() { return organizationId; }
    public void setOrganizationId(Long organizationId) { this.organizationId = organizationId; }

    public String getOrganizationName() { return organizationName; }
    public void setOrganizationName(String organizationName) { this.organizationName = organizationName; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public LocalDate getEventDate() { return eventDate; }
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }

    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }

    public EventMode getMode() { return mode; }
    public void setMode(EventMode mode) { this.mode = mode; }

    public String getVenueLocation() { return venueLocation; }
    public void setVenueLocation(String venueLocation) { this.venueLocation = venueLocation; }

    public String getOrganizerName() { return organizerName; }
    public void setOrganizerName(String organizerName) { this.organizerName = organizerName; }

    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }

    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }

    public String getBannerUrl() { return bannerUrl; }
    public void setBannerUrl(String bannerUrl) { this.bannerUrl = bannerUrl; }

    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }

    public String getGalleryUrlsJson() { return galleryUrlsJson; }
    public void setGalleryUrlsJson(String galleryUrlsJson) { this.galleryUrlsJson = galleryUrlsJson; }

    public String getPromoVideoUrl() { return promoVideoUrl; }
    public void setPromoVideoUrl(String promoVideoUrl) { this.promoVideoUrl = promoVideoUrl; }

    public Integer getMaxRegistrations() { return maxRegistrations; }
    public void setMaxRegistrations(Integer maxRegistrations) { this.maxRegistrations = maxRegistrations; }

    public int getTotalRegistrations() { return totalRegistrations; }
    public void setTotalRegistrations(int totalRegistrations) { this.totalRegistrations = totalRegistrations; }

    public Instant getRegistrationStart() { return registrationStart; }
    public void setRegistrationStart(Instant registrationStart) { this.registrationStart = registrationStart; }

    public Instant getRegistrationEnd() { return registrationEnd; }
    public void setRegistrationEnd(Instant registrationEnd) { this.registrationEnd = registrationEnd; }

    public EventStatus getStatus() { return status; }
    public void setStatus(EventStatus status) { this.status = status; }

    public String getTakedownReason() { return takedownReason; }
    public void setTakedownReason(String takedownReason) { this.takedownReason = takedownReason; }

    public boolean isOrgActive() { return orgActive; }
    public void setOrgActive(boolean orgActive) { this.orgActive = orgActive; }

    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
