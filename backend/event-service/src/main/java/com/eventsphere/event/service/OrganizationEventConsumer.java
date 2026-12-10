package com.eventsphere.event.service;

import com.eventsphere.common.events.KafkaTopics;
import com.eventsphere.common.events.OrganizationStatusChangedEvent;
import com.eventsphere.event.repository.EventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Keeps event visibility in sync when a platform admin activates or deactivates an organization.
 */
@Service
public class OrganizationEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrganizationEventConsumer.class);
    private final EventRepository eventRepository;

    public OrganizationEventConsumer(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @KafkaListener(topics = KafkaTopics.ORGANIZATION_STATUS_CHANGED, groupId = "event-service-group")
    @Transactional
    public void onOrganizationStatusChanged(OrganizationStatusChangedEvent event) {
        if (event == null || event.organizationId() == null) {
            return;
        }
        int updated = eventRepository.updateOrgActiveStatus(event.organizationId(), event.active());
        log.info("Synced orgActive={} for organizationId={} across {} events",
                event.active(), event.organizationId(), updated);
    }
}
