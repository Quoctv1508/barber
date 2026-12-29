package com.example.barber.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Body POST /api/admin/barbers: admin tạo tài khoản thợ (user role BARBER + dòng barbers).
// Không nhận branchId (server gán chi nhánh mặc định), ratingAvg, ratingCount.
public record BarberCreateRequest(
    @NotBlank(message = "Họ tên không được để trống")
    @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
    String fullName,

    @NotBlank(message = "Số điện thoại không được để trống")
    @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại phải gồm 10 số, bắt đầu bằng 0")
    String phone,

    @Email(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", message = "Email không hợp lệ")
    @Size(max = 150, message = "Email tối đa 150 ký tự")
    String email,

    @NotBlank(message = "Mật khẩu không được để trống")
    @Size(min = 6, max = 72, message = "Mật khẩu phải từ 6 đến 72 ký tự")
    String password,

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
