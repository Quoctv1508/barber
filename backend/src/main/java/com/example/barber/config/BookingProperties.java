package com.example.barber.config;

import java.time.Duration;
import java.time.ZoneId;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Tham số nghiệp vụ đặt lịch, đọc từ mục {@code booking.*} trong application.properties
 * (giá trị theo SPEC.md mục 5). Không hard-code các giá trị này trong code.
 * Duration viết dạng 15m, 2h, 30d.
 */
@ConfigurationProperties(prefix = "booking")
public record BookingProperties(
    ZoneId zone,                      // múi giờ hệ thống
    Duration slotStep,                // bước slot; giờ bắt đầu phải là bội số của bước này
    Duration minLeadTime,             // đặt trước giờ hẹn ít nhất
    Duration maxAdvance,              // đặt trước tối đa
    Duration customerCancelBefore,    // khách chỉ huỷ được khi còn ít nhất chừng này trước giờ hẹn
    Duration noShowAfter              // quá giờ hẹn chừng này mới được đánh NO_SHOW
) {
    // Sai cấu hình -> app dừng ngay lúc khởi động, không chạy với giá trị sai
    public BookingProperties {
        if (zone == null) {
            throw new IllegalArgumentException("booking.zone chưa được cấu hình");
        }
        requirePositive("booking.slot-step", slotStep);
        requirePositive("booking.min-lead-time", minLeadTime);
        requirePositive("booking.max-advance", maxAdvance);
        requirePositive("booking.customer-cancel-before", customerCancelBefore);
        requirePositive("booking.no-show-after", noShowAfter);
    }

    private static void requirePositive(String key, Duration value) {
        if (value == null) {
            throw new IllegalArgumentException(key + " chưa được cấu hình");
        }
        if (value.isZero() || value.isNegative()) {
            throw new IllegalArgumentException(key + " phải lớn hơn 0");
        }
    }
}
