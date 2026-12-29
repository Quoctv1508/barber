package com.example.barber.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Thợ: 1-1 với users có role BARBER (DATABASE.md mục 3.3)
@Entity
@Table(name = "barbers")
@Getter
@Setter
@NoArgsConstructor
public class Barber {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Tài khoản đăng nhập của thợ (họ tên, SĐT, email, ảnh nằm ở users)
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Column(columnDefinition = "TEXT")
    private String bio;

    @Column(name = "experience_years", nullable = false, columnDefinition = "TINYINT UNSIGNED")
    private Integer experienceYears = 0;

    // Cache, chỉ cập nhật khi có review mới (DATABASE.md mục 4.5). Không nhận từ request.
    @Column(name = "rating_avg", nullable = false, precision = 3, scale = 2)
    private BigDecimal ratingAvg = BigDecimal.ZERO.setScale(2);

    @Column(name = "rating_count", nullable = false)
    private Integer ratingCount = 0;

    // FALSE = đã khoá: không nhận lịch mới. Không xoá cứng.
    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
