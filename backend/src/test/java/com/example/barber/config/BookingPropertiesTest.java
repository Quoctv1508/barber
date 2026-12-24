package com.example.barber.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.BindException;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

// Đọc mục booking.* đúng như Spring đọc từ application.properties
class BookingPropertiesTest {

    private static Map<String, String> validConfig() {
        Map<String, String> m = new HashMap<>();
        m.put("booking.zone", "Asia/Ho_Chi_Minh");
        m.put("booking.slot-step", "15m");
        m.put("booking.min-lead-time", "30m");
        m.put("booking.max-advance", "30d");
        m.put("booking.customer-cancel-before", "2h");
        m.put("booking.no-show-after", "15m");
        return m;
    }

    private static BookingProperties bind(Map<String, String> config) {
        return new Binder(new MapConfigurationPropertySource(config))
                .bind("booking", BookingProperties.class)
                .get();
    }

    @Test
    void bind_validConfig_readsAllValues() {
        BookingProperties p = bind(validConfig());

        assertThat(p.zone()).isEqualTo(ZoneId.of("Asia/Ho_Chi_Minh"));
        assertThat(p.slotStep()).isEqualTo(Duration.ofMinutes(15));
        assertThat(p.minLeadTime()).isEqualTo(Duration.ofMinutes(30));
        assertThat(p.maxAdvance()).isEqualTo(Duration.ofDays(30));
        assertThat(p.customerCancelBefore()).isEqualTo(Duration.ofHours(2));
        assertThat(p.noShowAfter()).isEqualTo(Duration.ofMinutes(15));
    }

    @Test
    void bind_missingValue_fails() {
        Map<String, String> config = validConfig();
        config.remove("booking.slot-step");

        assertThatThrownBy(() -> bind(config))
                .isInstanceOf(BindException.class)
                .rootCause().hasMessageContaining("booking.slot-step");
    }

    @Test
    void bind_negativeValue_fails() {
        Map<String, String> config = validConfig();
        config.put("booking.customer-cancel-before", "-2h");

        assertThatThrownBy(() -> bind(config))
                .isInstanceOf(BindException.class)
                .rootCause().hasMessageContaining("booking.customer-cancel-before");
    }

    @Test
    void bind_invalidZone_fails() {
        Map<String, String> config = validConfig();
        config.put("booking.zone", "Mars/Olympus");

        assertThatThrownBy(() -> bind(config)).isInstanceOf(BindException.class);
    }

    @Test
    void appProperties_containBookingSection() throws Exception {
        // Mục booking trong application.properties phải đọc được (không thiếu, không sai đơn vị)
        java.util.Properties props = new java.util.Properties();
        try (var in = getClass().getResourceAsStream("/application.properties")) {
            props.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
        }
        Map<String, String> config = new HashMap<>();
        props.stringPropertyNames().stream()
                .filter(k -> k.startsWith("booking."))
                .forEach(k -> config.put(k, props.getProperty(k)));

        BookingProperties p = bind(config);
        assertThat(p.slotStep()).isEqualTo(Duration.ofMinutes(15));
        assertThat(p.zone()).isEqualTo(ZoneId.of("Asia/Ho_Chi_Minh"));
    }
}
