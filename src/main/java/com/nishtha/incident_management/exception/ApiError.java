package com.nishtha.incident_management.exception;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Standardized JSON error response returned by {@link GlobalExceptionHandler}.
 */
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
}
