package com.example.barber.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
     @NotBlank(message = "Họ tên không được để trống")
    @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
    String fullName,

    @Email(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", message = "Email không hợp lệ")
    @Size(max = 150, message = "Email tối đa 150 ký tự")
    String email,

    // Không bắt buộc; có thì phải là link http(s)
    @Pattern (regexp = "^https?://.+", message = "Link ảnh đại diện không hợp lệ")
    @Size(max = 500, message = "Link ảnh tối đa 500 ký tự")
    String avatarUrl
) {
    
}
