package com.example.barber;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * MySQL thật chạy trong Docker cho integration test (CLAUDE.md: ưu tiên Testcontainers, không dùng H2).
 * Dùng: thêm vào test @SpringBootTest
 *   @Import(TestcontainersConfiguration.class)
 *   @TestPropertySource(properties = "app.jwt.secret=" + TestcontainersConfiguration.TEST_JWT_SECRET)
 * Giữ đúng 2 annotation này ở mọi test -> Spring dùng chung 1 context (và 1 container).
 * - @ServiceConnection: Spring tự trỏ datasource vào container, bỏ qua spring.datasource.* của máy local.
 * - Flyway chạy toàn bộ migration trên container, ddl-auto=validate kiểm tra entity khớp schema.
 * - Spring giữ context giữa các test cùng cấu hình -> container chỉ khởi động 1 lần.
 * Cần Docker đang chạy.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    // JWT secret giả chỉ dùng cho test: base64 của "test-only-jwt-secret-barber-booking-32b" (39 byte)
    public static final String TEST_JWT_SECRET = "dGVzdC1vbmx5LWp3dC1zZWNyZXQtYmFyYmVyLWJvb2tpbmctMzJi";

    // Cùng phiên bản chính với DATABASE.md (MySQL 8.0, utf8mb4_unicode_ci)
    static final DockerImageName MYSQL_IMAGE = DockerImageName.parse("mysql:8.0");

    @Bean
    @ServiceConnection
    MySQLContainer mysqlContainer() {
        return new MySQLContainer(MYSQL_IMAGE)
                .withDatabaseName("barber_booking")
                .withCommand("--character-set-server=utf8mb4", "--collation-server=utf8mb4_unicode_ci");
    }
}
