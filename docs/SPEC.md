# Đặc tả: BarberBooking (hệ thống đặt lịch cắt tóc)

## 1. Mục tiêu sản phẩm
Customers đặt lịch cắt tóc online với barber và giờ trống cụ thể, giảm thời gian chờ tại tiệm.

## 2. Người dùng và vấn đề
- **Người dùng chính:** Customers từ 14 đến 45 tuổi có nhu cầu cắt tóc đặt lịch trên điện thoại và web pc
- **Vấn đề:** cắt tóc không có lịch hẹn gây cản trở và chờ đợi tới lượt


## 3. Phạm vi MVP

### Bắt buộc có
- Đăng ký, đăng nhập bằng Số điện thoại và mật khẩu, xem danh sách dịch vụ, giá, thời lượng, xem barber và lịch trống, xem lịch của mình
- Customers: Hủy lịch, đổi lịch, đặt lịch
- Barber: Cập nhật trạng thái lịch
- Admin: Hủy lịch(hủy mọi lịch hẹn không giới hạn thời gian), đổi lịch, đặt lịch, Cập nhật trạng thái lịch, Xem lịch của barber khác, Thiết lập lịch làm việc, ngày nghỉ, Quản lý barber (thêm, sửa, khóa), Quản lý dịch vụ và giá, Quản lý danh sách Customers hàng, Xem báo cáo (số lịch, doanh thu)
### Chưa làm (ngoài phạm vi MVP)
- Thanh toán online và voucher
- Thông báo qua SMS, Zalo hoặc push notification
- Đánh giá barber
- Báo cáo doanh thu chi tiết và thống kê nâng cao
- Nhiều chi nhánh


## 4. Stack công nghệ
- **Backend:** Java 11+, Spring Boot 4, Spring Security, Spring Data JPA, Flyway (quản lý schema)
- **Test backend:** JUnit 5, Testcontainers (MySQL thật)
- **Frontend:** TypeScript, React, Vite
- **Test frontend:** Vitest (unit), Playwright (end-to-end)
- **Database:** MySQL 8.0+ (InnoDB, utf8mb4_unicode_ci)
- **Xác thực:** JWT lưu trong httpOnly cookie
- **Lint và format:** ESLint và Prettier
- **Triển khai:** Docker Compose cho môi trường local

## 5. Ràng buộc và quy ước
### Tham số nghiệp vụ
- Bước đặt lịch: 15 phút. Giờ bắt đầu phải là bội số của 15 phút (09:00, 09:15, 09:30…). Thời lượng lịch hẹn bằng tổng thời lượng các dịch vụ đã chọn.
- Đặt lịch phải trước giờ hiện tại ít nhất 30 phút và không quá 30 ngày.
- Múi giờ hệ thống: `Asia/Ho_Chi_Minh`. Thời gian lưu trong database là giờ Việt Nam (DATETIME), không quy đổi sang UTC.
- Giờ mở cửa mặc định: 08:00–21:00, lưu theo chi nhánh. Giờ làm việc của từng barber là các ca trong tuần.
- Thời hạn hủy: khách chỉ hủy được lịch đang PENDING hoặc CONFIRMED và còn ít nhất 2 giờ trước giờ hẹn. Thợ và admin hủy lúc nào cũng được.
- Thời hạn giữ lịch chưa xác nhận: không áp dụng ở MVP.

### Ràng buộc kỹ thuật
- Số tiền lưu bằng số nguyên đơn vị đồng (VND), kiểu `DECIMAL(12,0)`, không dùng số thực.
- Không xóa cứng user, barber, dịch vụ: dùng `is_active = FALSE` để giữ lịch sử lịch hẹn.
- Mọi API trả về lỗi theo định dạng `{ status, message, fieldErrors, timestamp }`.
- Mật khẩu được băm bằng bcrypt, không bao giờ lưu dạng rõ.
- Không hard-code secret, đọc từ biến môi trường.

## 6. Tiêu chí hoàn thành MVP

### Tài khoản và phân quyền
- Customers đăng ký và đăng nhập được bằng số điện thoại.
- Admin tạo được tài khoản barber. Barber đăng nhập được nhưng không tự đăng ký.
- Customers không truy cập được màn hình admin hoặc barber, kể cả khi gõ trực tiếp URL hoặc gọi API. Có test cho điều này.
- Barber chỉ thấy và đổi trạng thái lịch của chính mình.

### Quản lý dữ liệu(admin)
- Thêm, sửa, tắt dịch vụ, giá và thời lượng.
- Thêm, sửa, khóa barber. Barber bị khóa không nhận được lịch mới. Lịch cũ của barber bị khóa sẽ thông báo đến admin khi xóa để đổi sang barber khác.
- Thiết lập giờ làm việc hằng tuần và ngày nghỉ cho từng barber.
- Admin xem, sửa và hủy được mọi lịch hẹn.

### Đặt lịch(Customers)
- Customers đi hết luồng: chọn dịch vụ → barber → ngày → giờ → xác nhận, mất không quá 6 thao tác.
- Giờ hiển thị là giờ trống thật, không chứa giờ ngoài giờ làm, giờ nghỉ hoặc giờ đã có lịch.
- Hai Customers đặt cùng một slot: chỉ một người thành công, người còn lại nhận lỗi rõ ràng. Có test đồng thời.
- Customers hủy được lịch trước thời hạn quy định. Sau thời hạn, nút hủy bị khóa.
- Lịch đã hủy hoặc `NO_SHOW` không chặn slot.
- Customers đặt lịch bắt buộc có tài khoản đăng nhập bằng số điện thoại. Khách hủy lịch bằng tài khoản của mình, hoặc nhờ admin hủy.


### Vận hành trong ngày(barber)
- Barber xem được lịch trong ngày và tuần, kèm tên Customers, SĐT và ghi chú.
- Đổi được trạng thái: xác nhận (`CONFIRMED`), bắt đầu phục vụ (`IN_PROGRESS`), hoàn thành (`COMPLETED`), không đến (`NO_SHOW`). Thợ có thể hủy lịch của chính mình.
- Trạng thái chuyển đúng theo sơ đồ. Chỉ cho phép các chuyển trạng thái dưới đây, còn lại bị từ chối.
- Trạng thái:
```
PENDING ──→ CONFIRMED ──→ IN_PROGRESS ──→ COMPLETED
   │            │
   │            ├──→ NO_SHOW
   │            └──→ CANCELLED
   └──→ CANCELLED
COMPLETED, CANCELLED, NO_SHOW: không chuyển sang trạng thái nào khác
```
- Khách hủy (`CANCELLED`) chỉ khi lịch đang `PENDING` hoặc `CONFIRMED` và còn ít nhất 2 giờ trước giờ hẹn. Thợ và admin hủy không giới hạn thời gian.
- `NO_SHOW` chỉ được đặt khi đã quá giờ bắt đầu của lịch hẹn 15 phút. Trước thời điểm đó, thợ chỉ có thể chuyển lịch sang `IN_PROGRESS`.

### Chất lượng và vận hành
- Các luồng chính (đặt lịch, hủy, chống trùng, phân quyền) có test tự động và đều pass.
- Giao diện dùng được trên điện thoại, kích thước màn hình tối thiểu 360px.
- Lỗi không làm app treo. Lỗi từ server được hiển thị thông báo dễ hiểu.


 