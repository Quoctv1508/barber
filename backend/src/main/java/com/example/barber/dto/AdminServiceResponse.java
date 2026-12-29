package com.example.barber.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.example.barber.entity.SalonService;
import com.example.barber.entity.ServiceCategory;

/**
 * Dịch vụ cho màn hình admin: có thêm active, createdAt.
 * Khác SalonServiceResponse (công khai, chỉ dịch vụ đang bật).
 */
public record AdminServiceResponse(
    Long id,
    Long categoryId,
    String categoryName,
    String name,
    String description,
    BigDecimal price,
    Integer durationMinutes,
    String imageUrl,
    Boolean active,
    LocalDateTime createdAt
) {
    // Cần category đã nạp sẵn (SalonServiceRepository dùng @EntityGraph)
    public static AdminServiceResponse from(SalonService s) {
        ServiceCategory c = s.getCategory();
        return new AdminServiceResponse(
            s.getId(),
            c != null ? c.getId() : null,
            c != null ? c.getName() : null,
            s.getName(),
            s.getDescription(),
            s.getPrice(),
            s.getDurationMinutes(),
            s.getImageUrl(),
            s.getActive(),
            s.getCreatedAt()
        );
    }
}
