package com.eventsphere.common.dto;

import java.time.Instant;
import java.util.Map;

/**
 * Standard API error payload returned across all EventSphere microservices.
 */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(Instant.now(), status, error, message, path, null);
    }

    public static ApiError validation(String message, String path, Map<String, String> fieldErrors) {
        return new ApiError(Instant.now(), 400, "Validation Failed", message, path, fieldErrors);
    }
}
