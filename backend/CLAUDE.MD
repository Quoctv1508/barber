# CLAUDE.md — Backend

## Stack
Java [17/21], Spring Boot 4, Spring Data JPA (Hibernate), Spring Security + JWT, Flyway, MySQL 8.

## Cấu trúc package
- `controller/`: nhận request, validate, gọi service, trả DTO. Không chứa logic nghiệp vụ.
- `service/`: logic nghiệp vụ, `@Transactional`.
- `repository/`: Spring Data JPA.
- `entity/`: entity và enum.
- `dto/`: Java `record` cho request và response.
- `security/`: JWT, filter, phân quyền.
- `exception/`: exception nghiệp vụ và `@RestControllerAdvice`.
- Migration: `src/main/resources/db/migration/V{n}__{mo_ta}.sql`. Không sửa file đã chạy.

## Quy tắc code
- Entity: `Long id` với `GenerationType.IDENTITY`.
- Enum: `@Enumerated(EnumType.STRING)`. Không bao giờ dùng ORDINAL.
- Entity dịch vụ tên `SalonService`, không tên `Service` (trùng `@Service` của Spring).
- `@ManyToOne` luôn `FetchType.LAZY`. Tránh N+1 bằng `JOIN FETCH` hoặc `@EntityGraph`.
- `open-in-view=false`: map sang DTO trong service, không truy cập lazy field ở controller.
- `ddl-auto=validate`: Hibernate không tạo hay sửa bảng.
- Không trả entity ra ngoài. Không trả `password_hash` trong bất kỳ response nào.
- Các field do server tính (`end_at`, `subtotal`, `total_price`, `discount`, `branch_id`, `code`, `rating_avg`, `rating_count`) không nhận từ request.
- Mã lỗi: 400 dữ liệu sai, 403 sai quyền, 404 không tìm thấy, 409 trùng giờ.

## Đặt lịch và trạng thái (phần rủi ro nhất)
- Toàn bộ luồng đặt lịch chạy trong một transaction. Khoá thợ bằng `PESSIMISTIC_WRITE` trước khi kiểm tra trùng. Chi tiết ở DATABASE.md mục 4.1.
- Giữ đúng thứ tự các bước kiểm tra trong 4.1. Không bỏ bước, không đổi thứ tự.
- Chuyển trạng thái chỉ qua một nơi duy nhất (ví dụ `AppointmentStateMachine`). Mỗi lần đổi phải ghi `appointment_status_logs`.
- Tăng `vouchers.used_count` bằng `UPDATE ... WHERE used_count < usage_limit` (hoặc khoá dòng voucher). Nếu không, hai đơn đồng thời có thể vượt giới hạn.
- Tính slot trống luôn động, không tạo bảng slot sinh sẵn (DATABASE.md mục 4.3).

## Test
- Unit test: logic slot, voucher, state machine.
- Integration test: hai request đặt cùng thợ cùng giờ song song, chỉ một được thành công.
- Ưu tiên Testcontainers MySQL. Không dùng H2 vì hành vi khác MySQL.