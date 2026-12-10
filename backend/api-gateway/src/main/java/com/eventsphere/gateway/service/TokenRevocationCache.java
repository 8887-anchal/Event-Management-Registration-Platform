package com.eventsphere.gateway.service;

import com.eventsphere.common.events.KafkaTopics;
import com.eventsphere.common.events.OrganizationStatusChangedEvent;
import com.eventsphere.common.events.TokenRevokedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Maintains an in-memory cache of revoked JWT IDs synchronized via Kafka logout events.
 */
@Service
public class TokenRevocationCache {

    private static final Logger log = LoggerFactory.getLogger(TokenRevocationCache.class);
    private final Map<String, Long> revokedTokens = new ConcurrentHashMap<>();

    private final Set<Long> inactiveOrgs = ConcurrentHashMap.newKeySet();

    // A unique group per instance: every gateway receives every event, and replays them after a restart.
    private static final String GROUP_ID = "#{'api-gateway-' + T(java.util.UUID).randomUUID()}";

    @KafkaListener(topics = KafkaTopics.ORGANIZATION_STATUS_CHANGED, groupId = GROUP_ID)
    public void onOrganizationStatusChanged(OrganizationStatusChangedEvent event) {
        if (event == null || event.organizationId() == null) {
            return;
        }
        if (event.active()) {
            inactiveOrgs.remove(event.organizationId());
        } else {
            inactiveOrgs.add(event.organizationId());
        }
    }

    public boolean isOrganizationInactive(Long orgId) {
        return orgId != null && inactiveOrgs.contains(orgId);
    }

    @KafkaListener(topics = KafkaTopics.AUTH_TOKEN_REVOKED, groupId = GROUP_ID)
    public void onTokenRevoked(TokenRevokedEvent event) {
        if (event != null && event.jti() != null) {
            revokedTokens.put(event.jti(), event.expiresAtEpochMillis());
            log.debug("Cached revoked token jti={}", event.jti());
        }
    }

    public boolean isRevoked(String jti) {
        if (jti == null) {
            return false;
        }
        Long expiresAt = revokedTokens.get(jti);
        if (expiresAt == null) {
            return false;
        }
        if (expiresAt < System.currentTimeMillis()) {
            revokedTokens.remove(jti);
            return false;
        }
        return true;
    }

    @Scheduled(fixedDelay = 300_000)
    public void purgeExpired() {
        long now = System.currentTimeMillis();
        revokedTokens.entrySet().removeIf(entry -> entry.getValue() < now);
    }
}
