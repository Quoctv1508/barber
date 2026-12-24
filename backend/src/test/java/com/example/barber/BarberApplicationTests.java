package com.example.barber;

import static org.assertj.core.api.Assertions.assertThat;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

// Khởi động toàn bộ app với MySQL trong Docker: Flyway chạy V1, V2 + Hibernate validate schema.
// Không phụ thuộc MySQL hay file .env trên máy.
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "app.jwt.secret=" + BarberApplicationTests.TEST_JWT_SECRET)
class BarberApplicationTests {

    // Giá trị giả chỉ dùng cho test: base64 của "test-only-jwt-secret-barber-booking-32b" (39 byte)
    static final String TEST_JWT_SECRET = "dGVzdC1vbmx5LWp3dC1zZWNyZXQtYmFyYmVyLWJvb2tpbmctMzJi";

    @Autowired DataSource dataSource;

    @Test
    void contextLoads_withMigratedSchema() {
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);

        // Đang chạy trên MySQL 8 của container, không phải DB local
        assertThat(jdbc.queryForObject("SELECT VERSION()", String.class)).startsWith("8.0");
        // Flyway đã chạy đủ migration và seed dữ liệu
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = TRUE", Integer.class))
                .isGreaterThanOrEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM services", Integer.class)).isPositive();
    }
}
