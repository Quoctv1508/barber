package com.example.barber.dto;

import java.time.LocalDateTime;

import com.example.barber.entity.TimeOff;

// Một khoảng nghỉ của thợ. Giờ VN "YYYY-MM-DDTHH:mm:ss".
public record TimeOffResponse(
    Long id,
    LocalDateTime startAt,
    LocalDateTime endAt,
    String reason
) {
    public static TimeOffResponse from(TimeOff t) {
        return new TimeOffResponse(t.getId(), t.getStartAt(), t.getEndAt(), t.getReason());
    }
}
