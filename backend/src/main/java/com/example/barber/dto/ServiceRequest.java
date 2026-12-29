package com.example.barber.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Body POST và PUT /api/admin/services (thêm và sửa dùng chung vì cùng các trường).
// Không có active: bật/tắt qua PATCH /{id}/active. description/imageUrl rỗng -> server lưu null.
public record ServiceRequest(
    // null = không thuộc nhóm nào (services.category_id NULL được)
    Long categoryId,

    @NotBlank(message = "Tên dịch vụ không được để trống")
    @Size(max = 150, message = "Tên dịch vụ tối đa 150 ký tự")
    String name,

    @Size(max = 1000, message = "Mô tả tối đa 1000 ký tự")
    String description,

    // Tiền VND số nguyên (DECIMAL(12,0), CHECK >= 0)
    @NotNull(message = "Giá không được để trống")
    @DecimalMin(value = "0", message = "Giá không được âm")
    @Digits(integer = 12, fraction = 0, message = "Giá phải là số nguyên, tối đa 12 chữ số")
    BigDecimal price,

    @NotNull(message = "Thời lượng không được để trống")
    @Min(value = 1, message = "Thời lượng phải từ 1 đến 480 phút")
    @Max(value = 480, message = "Thời lượng phải từ 1 đến 480 phút")
    Integer durationMinutes,

    @Pattern(regexp = "^https?://.+", message = "Link ảnh không hợp lệ")
    @Size(max = 500, message = "Link ảnh tối đa 500 ký tự")
    String imageUrl
) {
}
