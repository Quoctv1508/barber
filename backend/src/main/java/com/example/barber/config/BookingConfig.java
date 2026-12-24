package com.example.barber.config;

import java.time.Clock;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(BookingProperties.class)
public class BookingConfig {

    /**
     * Đồng hồ theo booking.zone. Lấy "bây giờ" bằng LocalDateTime.now(clock) thay vì
     * LocalDateTime.now(): luôn ra giờ VN kể cả khi server chạy UTC, và test cố định được thời gian.
     */
    @Bean
    public Clock clock(BookingProperties booking) {
        return Clock.system(booking.zone());
    }
}
