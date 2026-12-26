package com.example.barber.dto;

import jakarta.validation.constraints.NotNull;

// Body PATCH /api/admin/barbers/{id}/active: false = khoá, true = mở khoá
public record BarberActiveRequest(
    @NotNull(message = "Trạng thái không được để trống")
    Boolean active
) {
}
