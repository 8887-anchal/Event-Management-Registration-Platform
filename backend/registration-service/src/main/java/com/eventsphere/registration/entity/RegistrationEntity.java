package com.eventsphere.registration.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "registrations", indexes = {
        @Index(name = "idx_reg_code", columnList = "registrationCode", unique = true),
        @Index(name = "idx_reg_event_created", columnList = "eventId, createdAt"),
        @Index(name = "idx_reg_org_created", columnList = "organizationId, createdAt"),
        @Index(name = "idx_reg_event_ticket", columnList = "eventId, ticketCategoryId"),
        @Index(name = "idx_reg_email", columnList = "attendeeEmail")
})
public class RegistrationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String registrationCode;

    @Column(nullable = false)
    private Long eventId;

    @Column(nullable = false, length = 200)
    private String eventSlug;

    @Column(nullable = false, length = 180)
    private String eventTitle;

    @Column(nullable = false, length = 40)
    private String eventDate;

    @Column(nullable = false, length = 40)
    private String eventTimeRange;

    @Column(nullable = false, length = 300)
    private String venueLocation;

    @Column(nullable = false)
    private Long organizationId;

    @Column(nullable = false, length = 150)
    private String organizationName;

    @Column(nullable = false)
    private Long ticketCategoryId;

    @Column(nullable = false, length = 100)
    private String ticketCategoryName;

    @Column(nullable = false, length = 150)
    private String attendeeName;

    @Column(nullable = false, length = 180)
    private String attendeeEmail;

    @Column(length = 30)
    private String attendeePhone;

    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String answersJson;

    @Column(nullable = false, length = 500)
    private String qrPayload;

    @Column(nullable = false)
    private boolean checkedIn = false;

    private Instant checkedInAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRegistrationCode() { return registrationCode; }
    public void setRegistrationCode(String registrationCode) { this.registrationCode = registrationCode; }

    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }

    public String getEventSlug() { return eventSlug; }
    public void setEventSlug(String eventSlug) { this.eventSlug = eventSlug; }

    public String getEventTitle() { return eventTitle; }
    public void setEventTitle(String eventTitle) { this.eventTitle = eventTitle; }

    public String getEventDate() { return eventDate; }
    public void setEventDate(String eventDate) { this.eventDate = eventDate; }

    public String getEventTimeRange() { return eventTimeRange; }
    public void setEventTimeRange(String eventTimeRange) { this.eventTimeRange = eventTimeRange; }

    public String getVenueLocation() { return venueLocation; }
    public void setVenueLocation(String venueLocation) { this.venueLocation = venueLocation; }

    public Long getOrganizationId() { return organizationId; }
    public void setOrganizationId(Long organizationId) { this.organizationId = organizationId; }

    public String getOrganizationName() { return organizationName; }
    public void setOrganizationName(String organizationName) { this.organizationName = organizationName; }

    public Long getTicketCategoryId() { return ticketCategoryId; }
    public void setTicketCategoryId(Long ticketCategoryId) { this.ticketCategoryId = ticketCategoryId; }

    public String getTicketCategoryName() { return ticketCategoryName; }
    public void setTicketCategoryName(String ticketCategoryName) { this.ticketCategoryName = ticketCategoryName; }

    public String getAttendeeName() { return attendeeName; }
    public void setAttendeeName(String attendeeName) { this.attendeeName = attendeeName; }

    public String getAttendeeEmail() { return attendeeEmail; }
    public void setAttendeeEmail(String attendeeEmail) { this.attendeeEmail = attendeeEmail; }

    public String getAttendeePhone() { return attendeePhone; }
    public void setAttendeePhone(String attendeePhone) { this.attendeePhone = attendeePhone; }

    public String getAnswersJson() { return answersJson; }
    public void setAnswersJson(String answersJson) { this.answersJson = answersJson; }

    public String getQrPayload() { return qrPayload; }
    public void setQrPayload(String qrPayload) { this.qrPayload = qrPayload; }

    public boolean isCheckedIn() { return checkedIn; }
    public void setCheckedIn(boolean checkedIn) { this.checkedIn = checkedIn; }

    public Instant getCheckedInAt() { return checkedInAt; }
    public void setCheckedInAt(Instant checkedInAt) { this.checkedInAt = checkedInAt; }

    public Instant getCreatedAt() { return createdAt; }
}
