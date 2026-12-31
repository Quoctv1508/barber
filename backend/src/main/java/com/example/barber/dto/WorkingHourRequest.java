package com.example.barber.dto;

import java.time.LocalTime;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// Một ca trong body PUT /api/admin/barbers/{id}/working-hours. Giờ dạng "HH:mm" (giờ VN).
// Luật nghiệp vụ (trong giờ mở cửa, bội số bước slot, không chồng ca) kiểm tra ở BarberScheduleService.
public record WorkingHourRequest(
    @NotNull(message = "Chưa chọn ngày")
    @Min(value = 1, message = "Ngày phải từ 1 (Thứ 2) đến 7 (Chủ nhật)")
    @Max(value = 7, message = "Ngày phải từ 1 (Thứ 2) đến 7 (Chủ nhật)")
    Integer dayOfWeek,

    @NotNull(message = "Giờ bắt đầu không được để trống")
    LocalTime startTime,

    @NotNull(message = "Giờ kết thúc không được để trống")
    LocalTime endTime
) {
}
