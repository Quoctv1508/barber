package com.example.barber.dto;

import jakarta.validation.constraints.NotNull;

// Body PATCH /api/admin/services/{id}/active: false = tắt, true = bật lại
public record ServiceActiveRequest(
    @NotNull(message = "Trạng thái không được để trống")
    Boolean active
) {
}
