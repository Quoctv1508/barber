// Kiểu dữ liệu lịch làm của thợ (/api/admin/barbers/{id}/working-hours). DATABASE.md mục 3.7, 4.7.
// Giờ luôn là chuỗi "HH:mm" giờ VN. dayOfWeek: 1 = Thứ 2 … 7 = Chủ nhật (khác Date.getDay(): CN = 0).

// Một ca trả về, khớp với WorkingHourResponse.java
export type WorkingHour = {
  id: number
  dayOfWeek: number
  startTime: string // "HH:mm"
  endTime: string
}

// Response GET và PUT, khớp với WorkingHoursResponse.java.
// Kèm giờ mở cửa chi nhánh và bước slot để màn hình biết giới hạn, không viết cứng ở frontend.
export type WorkingHoursResponse = {
  barberId: number
  openTime: string // "HH:mm"
  closeTime: string
  stepMinutes: number // booking.slot-step: giờ ca phải là bội số
  shifts: WorkingHour[] // sắp theo ngày rồi giờ bắt đầu
}

// Một ca trong body PUT, khớp với WorkingHourRequest.java
export type WorkingHourRequest = {
  dayOfWeek: number
  startTime: string
  endTime: string
}

// Body PUT, khớp với WorkingHoursRequest.java: toàn bộ ca cả tuần, thay hết ca cũ.
// Lỗi trả theo vị trí trong mảng: fieldErrors["shifts[0].endTime"].
export type WorkingHoursRequest = {
  shifts: WorkingHourRequest[]
}

// Một khoảng nghỉ / bận đột xuất, khớp với TimeOffResponse.java (GET /time-off chỉ trả khoảng chưa kết thúc)
export type TimeOff = {
  id: number
  startAt: string // "YYYY-MM-DDTHH:mm:ss" giờ VN, không có Z
  endAt: string
  reason: string | null
}

// Body POST /api/admin/barbers/{id}/time-off, khớp với TimeOffRequest.java
export type TimeOffRequest = {
  startAt: string // "YYYY-MM-DDTHH:mm:ss"
  endAt: string
  reason?: string | null
}

// Dữ liệu trên form thêm khoảng nghỉ (chỉ dùng ở frontend): ngày từ <input type="date"> ("YYYY-MM-DD"),
// giờ từ ô chọn mốc 15 phút ("HH:mm"). Khi gửi ghép thành "YYYY-MM-DDTHH:mm:00", coi là giờ VN, không thêm Z.
export type TimeOffForm = {
  startDate: string
  startTime: string
  endDate: string
  endTime: string
  reason: string
}
