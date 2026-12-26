package com.example.barber.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.example.barber.entity.Barber;
import com.example.barber.entity.User;

/**
 * Thông tin thợ cho màn hình admin: có SĐT, email, trạng thái khoá.
 * Khác với Barber công khai (DATABASE.md mục 5) dùng cho khách khi đặt lịch, không có SĐT/email.
 * Không có passwordHash.
 */
public record AdminBarberResponse(
    Long id,
    Long userId,
    String fullName,
    String phone,
    String email,
    String avatarUrl,
    Long branchId,
    String branchName,
    String bio,
    Integer experienceYears,
    BigDecimal ratingAvg,
    Integer ratingCount,
    Boolean active,
    LocalDateTime createdAt
) {
    // Cần user và branch đã nạp sẵn (BarberRepository dùng @EntityGraph)
    public static AdminBarberResponse from(Barber b) {
        User u = b.getUser();
        return new AdminBarberResponse(
            b.getId(),
            u.getId(),
            u.getFullName(),
            u.getPhone(),
            u.getEmail(),
            u.getAvatarUrl(),
            b.getBranch().getId(),
            b.getBranch().getName(),
            b.getBio(),
            b.getExperienceYears(),
            b.getRatingAvg(),
            b.getRatingCount(),
            b.getActive(),
            b.getCreatedAt()
        );
    }
}
