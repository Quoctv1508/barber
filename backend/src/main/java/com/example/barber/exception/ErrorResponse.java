package com.example.barber.exception;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

// Không có lỗi theo field thì bỏ hẳn key "fieldErrors" khỏi JSON cho gọn
@JsonInclude (JsonInclude.Include.NON_EMPTY)
public record ErrorResponse(
        int status,
        String message,
        Map<String, String> fieldErrors,
        LocalDateTime timestamp) {
    // clock theo booking.zone -> timestamp là giờ VN dạng YYYY-MM-DDTHH:mm:ss, kể cả khi server chạy UTC
    public static ErrorResponse of(int status, String message, Map<String, String> fieldErrors, Clock clock) {
        return new ErrorResponse(status, message, fieldErrors,
                LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
    }
}
