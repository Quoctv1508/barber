package com.example.barber.dto;

import java.time.LocalTime;

import com.example.barber.entity.WorkingHour;
import com.fasterxml.jackson.annotation.JsonFormat;

// Một ca làm trả về cho admin. Giờ luôn dạng "HH:mm" (ca làm là bội số bước slot nên không có giây).
public record WorkingHourResponse(
    Long id,
    Integer dayOfWeek, // 1 = Thứ 2 … 7 = Chủ nhật
    @JsonFormat(pattern = "HH:mm") LocalTime startTime,
    @JsonFormat(pattern = "HH:mm") LocalTime endTime
) {
    public static WorkingHourResponse from(WorkingHour w) {
        return new WorkingHourResponse(w.getId(), w.getDayOfWeek(), w.getStartTime(), w.getEndTime());
    }
}
