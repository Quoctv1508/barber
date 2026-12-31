package com.example.barber.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Body POST /api/admin/barbers/{id}/time-off. Giờ VN dạng "YYYY-MM-DDTHH:mm:ss", không có Z.
// Luật nghiệp vụ (kết thúc sau bắt đầu, ở tương lai, bội số bước slot, không chồng) ở BarberScheduleService.
public record TimeOffRequest(
    @NotNull(message = "Thời gian bắt đầu không được để trống")
    LocalDateTime startAt,

    @NotNull(message = "Thời gian kết thúc không được để trống")
    LocalDateTime endAt,

    @Size(max = 255, message = "Lý do tối đa 255 ký tự")
    String reason
) {
}
