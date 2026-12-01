package com.example.barber.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;


public record RegisterRequest(
    @NotBlank(message = "Họ tên không được để trống")
    @Size(max = 100)
    String fullname,

    @NotBlank 
    @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại phải gồm 10 số, bắt đầu bằng 0")
    String phone,

    @Email 
    String email,

    @NotBlank 
    @Size(min = 8, max = 72, message = "Mật khẩu phải từ 8-72 ký tự")
    String password


) {
}
