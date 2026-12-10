package com.eventsphere.event.repository;

import com.eventsphere.event.entity.EventLandingConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EventLandingConfigRepository extends JpaRepository<EventLandingConfig, Long> {
    Optional<EventLandingConfig> findByEventId(Long eventId);
    void deleteByEventId(Long eventId);
}
