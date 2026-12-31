-- Ngày nghỉ / bận đột xuất của thợ (DATABASE.md mục 3.8, 4.7). Đúng DDL ở DATABASE.md mục 6.
-- start_at / end_at là giờ Việt Nam (DATETIME, không quy đổi UTC).
CREATE TABLE time_off (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  barber_id  BIGINT NOT NULL,
  start_at   DATETIME NOT NULL,
  end_at     DATETIME NOT NULL,
  reason     VARCHAR(255) NULL,
  CONSTRAINT fk_to_barber FOREIGN KEY (barber_id) REFERENCES barbers(id) ON DELETE CASCADE,
  CONSTRAINT chk_to_time CHECK (end_at > start_at),
  KEY idx_to_barber_time (barber_id, start_at, end_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
