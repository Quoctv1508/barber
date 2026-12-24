# CLAUDE.md: Barber Booking

## Tổng quan
Hệ thống đặt lịch cho tiệm barber nhiều chi nhánh:
- `backend/`: REST API (Java, Spring Boot, MySQL)
- `frontend/`: web app (React + TypeScript) cho khách, thợ và admin

## Nguồn sự thật
- Schema, quy tắc nghiệp vụ, state machine, phân quyền: **`docs/DATABASE.md`**.
- Trước khi sửa entity, repository, API đặt lịch, trạng thái lịch hẹn hoặc phân quyền, đọc mục liên quan trong DATABASE.md.
- Nếu code và DATABASE.md mâu thuẫn, dừng lại và hỏi tôi. Không tự chọn một bên.
- Đổi schema: tạo migration Flyway mới và cập nhật DATABASE.md trong cùng một thay đổi.

## Quy tắc chung
- Tiền: VND, số nguyên. Không dùng float/double.
- Thời gian: giờ Việt Nam (`Asia/Ho_Chi_Minh`), định dạng `YYYY-MM-DDTHH:mm:ss`, không có `Z`.
- JSON API dùng camelCase.
- Không xoá cứng user, barber, service. Dùng `is_active = FALSE`.
- Không commit secret. `.env` và file cấu hình local phải nằm trong `.gitignore`.
- Tham số nghiệp vụ (slot, múi giờ, thời hạn hủy) nằm trong `docs/spec.md` mục 5 và `application.properties` mục `booking`. Không hard-code các giá trị này trong code.

## Cách làm việc với Claude
- Thay đổi API contract: sửa DTO backend trước, sau đó đồng bộ type TypeScript, và nói rõ đã đổi gì ở cả hai phía.
- Trước khi sửa nhiều file, trình bày kế hoạch ngắn và chờ tôi xác nhận.
- Mỗi lần chỉ làm một việc nhỏ.
- Chạy test liên quan trước khi báo hoàn thành.
- Không tự thêm thư viện lớn hoặc nâng phiên bản framework khi chưa hỏi.

## Lệnh thường dùng
- Backend: `cd backend && ./mvnw spring-boot:run`, `./mvnw test`
- Frontend: `cd frontend && npm install && npm run dev`, `npm test`, `npm run lint`
- MySQL local: `localhost:3306`, database `barber_booking`