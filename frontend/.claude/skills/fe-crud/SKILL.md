---
name: frontend-crud
description: Dùng khi tạo hoặc sửa màn hình danh sách, thêm, sửa, khoá/mở khoá trong frontend React + TypeScript của dự án BarberBooking (dịch vụ, barber, khách hàng, giờ làm, ngày nghỉ, lịch hẹn).
---

# Frontend CRUD cho BarberBooking

## 1. Đọc trước khi code
- `CLAUDE.md`: cách làm việc.
- `docs/DATABASE.md`: tên trường, quy tắc nghiệp vụ (mục 4), kiểu TypeScript (mục 5).
- `docs/SPEC.md`: phạm vi MVP, tiêu chí hoàn thành.
- `DESIGN.md` nếu có: màu, font, bố cục.
- Controller và DTO trong `backend/`: endpoint, request, response thật.
- `frontend/src/`: cấu trúc, API client, router, component đang có. Làm theo mẫu sẵn có.

Nếu tài liệu và code mâu thuẫn, hoặc endpoint chưa tồn tại: **dừng lại và hỏi**. Không đoán đường dẫn, không giả dữ liệu như đã chạy thật.

## 2. Quy trình
1. Làm **một thực thể, một việc nhỏ** mỗi lần.
2. Trình bày kế hoạch (file sẽ sửa, endpoint sẽ gọi) và **chờ xác nhận** trước khi sửa nhiều file.
3. Thứ tự: type → hàm gọi API → danh sách → form thêm/sửa → khoá/mở khoá → test.
4. Đổi API contract: sửa DTO backend trước, rồi đồng bộ type TypeScript, báo rõ cả hai phía.
5. Không thêm thư viện lớn khi chưa hỏi.

## 3. Các thực thể

| Thực thể | Ai | Thao tác | Lưu ý |
|---|---|---|---|
| Dịch vụ | Admin | Xem, thêm, sửa, tắt | `price` ≥ 0, số nguyên; `durationMinutes` > 0 |
| Barber | Admin | Xem, thêm, sửa, khoá | Thêm barber kéo theo tạo tài khoản; barber không tự đăng ký |
| Khách hàng | Admin | Xem, quản lý | Hỏi rõ được sửa trường nào; không xoá cứng |
| Giờ làm | Admin, barber (của mình) | Xem, thêm, sửa, xoá ca | `dayOfWeek` 1 = Thứ 2 … 7 = CN |
| Ngày nghỉ | Admin, barber (của mình) | Xem, thêm, sửa, xoá | `endAt` > `startAt` |
| Lịch hẹn | Theo vai trò | Đặt, xem, đổi lịch, đổi trạng thái, huỷ | Không xoá |

**Không làm (ngoài MVP):** thanh toán, voucher, đánh giá, thông báo, nhiều chi nhánh, báo cáo chi tiết.

## 4. Quy tắc bắt buộc

### Dữ liệu
- JSON camelCase. Không dùng `any`.
- **Xoá dịch vụ, barber, user = đặt `isActive = false`.** Nút ghi "Khoá" hoặc "Tắt", không ghi "Xoá", và có hộp xác nhận.
- Tiền: số nguyên VND, hiển thị bằng `Intl.NumberFormat('vi-VN')`.
- Thời gian: chuỗi `YYYY-MM-DDTHH:mm:ss` giờ Việt Nam. **Không dùng `toISOString()`**, không thêm `Z`.
- `Date.getDay()` trả CN = 0, phải đổi sang 7.
- Không gửi từ client: `endAt`, `subtotal`, `totalPrice`, `branchId`, `code` của lịch hẹn.
- `barbers.branch_id` là bắt buộc dù MVP chỉ một chi nhánh: xem backend xử lý thế nào, không làm màn hình chọn chi nhánh.

### API và xác thực
- Gọi API qua một client dùng chung.
- JWT nằm trong cookie httpOnly: gửi kèm cookie (`credentials: 'include'` với fetch), không lưu token vào `localStorage`.
- Lỗi có dạng `{ status, message, fieldErrors, timestamp }`. Đọc DTO để biết hình dạng `fieldErrors`.
  - 400: gắn lỗi vào đúng ô nhập.
  - 401: chuyển về đăng nhập. 403: báo không có quyền.
  - 404: báo không tìm thấy và tải lại danh sách.
  - 409: báo giờ đã có người đặt, tải lại giờ trống.
  - Lỗi mạng, 500: thông báo dễ hiểu, có nút thử lại.

### Phân quyền
- Route admin và barber phải được chặn theo vai trò. Ẩn nút không thay cho kiểm tra ở backend.
- Barber chỉ thấy và đổi trạng thái lịch của mình.

### Lịch hẹn
- Chuyển trạng thái hợp lệ:
  - `PENDING` → `CONFIRMED`, `CANCELLED`
  - `CONFIRMED` → `IN_PROGRESS`, `NO_SHOW`, `CANCELLED`
  - `IN_PROGRESS` → `COMPLETED`
- Chỉ hiện nút cho bước hợp lệ.
- `NO_SHOW` chỉ sau giờ hẹn 15 phút.
- Khách chỉ huỷ khi `PENDING`/`CONFIRMED` và còn ≥ 2 giờ; quá hạn thì khoá nút và giải thích.
- Giờ trống lấy từ `GET /api/barbers/{id}/slots`, không tự tính ở frontend.
- Luồng đặt lịch: dịch vụ → barber → ngày → giờ → xác nhận, không quá 6 thao tác.
- **Đổi lịch:** DATABASE.md chưa mô tả. Hỏi trước khi làm.
- **Khoá barber còn lịch hẹn:** phải báo admin để đổi sang barber khác. Kiểm tra backend hỗ trợ chưa.

## 5. Yêu cầu cho mỗi màn hình
- Đủ trạng thái: đang tải, trống, lỗi, thành công.
- Danh sách: tìm kiếm, lọc theo trạng thái; phân trang nếu API hỗ trợ.
- Form: có label, kiểm tra trước khi gửi, khoá nút gửi khi đang xử lý, giữ dữ liệu khi lỗi.
- Dùng tốt từ 360px đến máy tính; bảng chuyển thành thẻ trên điện thoại.
- Vùng bấm ≥ 44px, dùng được bằng bàn phím.

## 6. Kiểm tra trước khi báo xong
- Viết test Vitest cho logic và form; test Playwright cho luồng chính và phân quyền.
- Chạy `cd frontend && npm test && npm run lint`.
- Báo lại: đã làm gì, endpoint nào đã gọi, điều gì chưa kiểm tra được.
