package com.eventsphere.event.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.DynamicUpdate;

// Update only changed columns, so an organizer's edit cannot overwrite seat counters
// that concurrent registrations have just incremented.
@Entity
@DynamicUpdate
@Table(name = "ticket_categories", indexes = {
        @Index(name = "idx_ticket_event", columnList = "eventId, sortOrder")
})
public class TicketCategoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long eventId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 400)
    private String description;

    @Column(nullable = false)
    private int capacity;

    @Column(nullable = false)
    private int registeredCount = 0;

    @Column(nullable = false)
    private int sortOrder = 0;

    @Column(nullable = false)
    private boolean active = true;

    public int getRemainingSeats() {
        return Math.max(0, capacity - registeredCount);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }

    public int getRegisteredCount() { return registeredCount; }
    public void setRegisteredCount(int registeredCount) { this.registeredCount = registeredCount; }

    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
