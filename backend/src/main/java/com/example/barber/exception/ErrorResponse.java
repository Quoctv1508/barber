package com.example.barber.exception;

import java.time.LocalDateTime;

/**
 * ErrorResponse
 */
public record ErrorResponse(
    int status,
    String message,
    LocalDateTime timestamp
) {
}