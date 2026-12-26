package com.example.barber.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Body PUT /api/admin/barbers/{id}. Không đổi SĐT (dùng đăng nhập), mật khẩu, chi nhánh, trạng thái khoá.
// email/avatarUrl/bio gửi null hoặc chuỗi rỗng -> server lưu null.
public record BarberUpdateRequest(
    @NotBlank(message = "Họ tên không được để trống")
    @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
    String fullName,

    @Email(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", message = "Email không hợp lệ")
    @Size(max = 150, message = "Email tối đa 150 ký tự")
    String email,

    @Pattern(regexp = "^https?://.+", message = "Link ảnh đại diện không hợp lệ")
    @Size(max = 500, message = "Link ảnh tối đa 500 ký tự")
    String avatarUrl,

    @Size(max = 1000, message = "Giới thiệu tối đa 1000 ký tự")
    String bio,

    @NotNull(message = "Số năm kinh nghiệm không được để trống")
    @Min(value = 0, message = "Số năm kinh nghiệm phải từ 0 đến 60")
    @Max(value = 60, message = "Số năm kinh nghiệm phải từ 0 đến 60")
    Integer experienceYears
) {
}
