package com.eventsphere.registration.service;

import com.eventsphere.common.dto.ApiError;
import com.eventsphere.registration.dto.RegistrationDtos.EventSummarySnapshot;
import com.eventsphere.registration.dto.RegistrationDtos.ReservedSeatSnapshot;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Component
public class EventServiceClient {

    private static final Logger log = LoggerFactory.getLogger(EventServiceClient.class);

    private final RestClient restClient;
    private final String internalSecret;
    private final ObjectMapper objectMapper;

    public EventServiceClient(
            RestClient eventServiceRestClient,
            @Value("${app.internal-secret}") String internalSecret,
            ObjectMapper objectMapper
    ) {
        this.restClient = eventServiceRestClient;
        this.internalSecret = internalSecret;
        this.objectMapper = objectMapper;
    }

    public ReservedSeatSnapshot reserveSeat(Long eventId, Long ticketCategoryId) {
        try {
            return restClient.post()
                    .uri("/api/internal/events/{eventId}/reserve-seat", eventId)
                    .header("X-Internal-Secret", internalSecret)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("ticketCategoryId", ticketCategoryId))
                    .retrieve()
                    .body(ReservedSeatSnapshot.class);
        } catch (HttpClientErrorException ex) {
            String message = extractMessage(ex);
            throw new ResponseStatusException(HttpStatus.valueOf(ex.getStatusCode().value()), message);
        }
    }

    public void releaseSeat(Long eventId, Long ticketCategoryId) {
        try {
            restClient.post()
                    .uri("/api/internal/events/{eventId}/release-seat", eventId)
                    .header("X-Internal-Secret", internalSecret)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("ticketCategoryId", ticketCategoryId))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.error("Seat release failed for eventId={} ticketCategoryId={}; the count needs manual correction",
                    eventId, ticketCategoryId, ex);
        }
    }

    public EventSummarySnapshot getEventSummary(Long eventId) {
        try {
            return restClient.get()
                    .uri("/api/internal/events/{eventId}/summary", eventId)
                    .header("X-Internal-Secret", internalSecret)
                    .retrieve()
                    .body(EventSummarySnapshot.class);
        } catch (HttpClientErrorException ex) {
            throw new ResponseStatusException(HttpStatus.valueOf(ex.getStatusCode().value()), extractMessage(ex));
        }
    }

    private String extractMessage(HttpClientErrorException ex) {
        try {
            ApiError error = objectMapper.readValue(ex.getResponseBodyAsString(), ApiError.class);
            if (error.message() != null && !error.message().isBlank()) {
                return error.message();
            }
        } catch (Exception ignored) {
        }
        return ex.getStatusText();
    }
}
