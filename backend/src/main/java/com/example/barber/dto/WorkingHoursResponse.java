package com.example.barber.dto;

import java.time.LocalTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * Lịch làm tuần của 1 thợ (GET và PUT /api/admin/barbers/{id}/working-hours).
 * Kèm giờ mở cửa chi nhánh và bước slot để màn hình biết giới hạn, không phải viết cứng ở frontend.
 */
public record WorkingHoursResponse(
    Long barberId,
    @JsonFormat(pattern = "HH:mm") LocalTime openTime,  // giờ mở cửa chi nhánh của thợ
    @JsonFormat(pattern = "HH:mm") LocalTime closeTime, // giờ đóng cửa
    int stepMinutes,                                    // booking.slot-step: giờ ca phải là bội số
    List<WorkingHourResponse> shifts                    // sắp theo ngày rồi giờ bắt đầu
) {
}
