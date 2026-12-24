package com.example.barber.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
    @NotBlank(message = "Số điện thoại không được để trống")
    String phone,

    @NotBlank(message = "Mật khẩu không được để trống")
    String password
) {
}
