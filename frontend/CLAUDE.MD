# CLAUDE.md — Frontend

## Stack
React + TypeScript, [Vite / Next.js], [React Router], [TanStack Query / Axios], [UI library].

## Cấu trúc
- `src/api/`: hàm gọi API, mỗi resource một file (`appointments.ts`, `barbers.ts`).
- `src/types/`: type khớp DATABASE.md mục 5 (`Role`, `AppointmentStatus`, `Appointment`, ...).
- `src/features/booking/`: luồng đặt lịch (dịch vụ → thợ → giờ → xác nhận).
- `src/features/barber/`, `src/features/admin/`: màn hình theo vai trò.
- `src/components/`: UI dùng chung.
- `src/utils/`: format tiền, format ngày. Không chứa logic nghiệp vụ.

## Quy tắc
- Không tự tính slot trống, tổng tiền, giảm giá, `end_at` ở frontend. Backend trả về, frontend hiển thị. Khi gửi đặt lịch, dùng kết quả từ server.
- Tiền: `Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })`.
- Ngày giờ: coi chuỗi `YYYY-MM-DDTHH:mm:ss` là giờ VN. Không thêm `Z`.
- `Date.getDay()` trả CN = 0, còn backend dùng 1..7 với 7 = CN. Phải convert khi làm việc với `working_hours`.
- Enum dùng union type (`type Role = 'CUSTOMER' | ...`), không dùng `enum` của TS.
- Khi nhận lỗi 409 (trùng giờ): báo khách chọn giờ khác và tải lại danh sách slot.
- Mọi lời gọi API đi qua `src/api/`. Không gọi `fetch` trực tiếp trong component.

## Lệnh
- `npm run dev`, `npm test`, `npm run lint`, `npm run build`