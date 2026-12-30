package com.example.barber.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Body PUT /api/admin/barbers/{id}/working-hours: toàn bộ ca của cả tuần, thay hết ca cũ.
// Mảng rỗng = thợ nghỉ cả tuần. Lỗi trả theo vị trí: fieldErrors["shifts[0].endTime"].
public record WorkingHoursRequest(
        @NotNull(message = "Thiếu danh sách ca làm") @Size(max = 50, message = "Tối đa 50 ca mỗi tuần") List<@Valid @NotNull(message = "Ca làm không được để trống") WorkingHourRequest> shifts) {
}
