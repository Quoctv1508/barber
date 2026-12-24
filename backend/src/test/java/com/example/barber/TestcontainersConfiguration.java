package com.example.barber;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * MySQL thật chạy trong Docker cho integration test (CLAUDE.md: ưu tiên Testcontainers, không dùng H2).
 * Dùng: thêm @Import(TestcontainersConfiguration.class) vào test @SpringBootTest.
 * - @ServiceConnection: Spring tự trỏ datasource vào container, bỏ qua spring.datasource.* của máy local.
 * - Flyway chạy toàn bộ migration trên container, ddl-auto=validate kiểm tra entity khớp schema.
 * - Spring giữ context giữa các test cùng cấu hình -> container chỉ khởi động 1 lần.
 * Cần Docker đang chạy.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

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
