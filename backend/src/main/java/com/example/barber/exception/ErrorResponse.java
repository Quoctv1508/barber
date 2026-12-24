package com.example.barber.exception;

import java.time.LocalDateTime;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

// Không có lỗi theo field thì bỏ hẳn key "fieldErrors" khỏi JSON cho gọn
@JsonInclude (JsonInclude.Include.NON_EMPTY)
public record ErrorResponse(
        int status,
        String message,
        Map<String, String> fieldErrors,
        LocalDateTime timestamp) {
    public static ErrorResponse of(int status, String message, Map<String, String> fieldErrors) {
        return new ErrorResponse(status, message, fieldErrors, LocalDateTime.now());
    }
}