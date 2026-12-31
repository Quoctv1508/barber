import type { FieldErrors } from '../api/api'
import type { FormErrors } from '../types/form'
import type { TimeOff, TimeOffForm, TimeOffRequest } from '../types/schedule'
import { formatDateTime } from './format'
import { toMinutes } from './schedule'

// ---------------------------------------------------------------------------
// Form thêm khoảng nghỉ (DATABASE.md mục 4.7). Kiểm tra trước những gì biết được ở frontend;
// "đã kết thúc" và "trùng khoảng nghỉ khác" để server kiểm tra (server biết giờ hiện tại VN và dữ liệu thật).
// Lỗi của cả dòng "Từ" gắn vào startDate, dòng "Đến" gắn vào endDate (mỗi dòng hiện 1 lỗi).
// ---------------------------------------------------------------------------

export const TIME_OFF_REASON_MAX = 255

const DATE = /^\d{4}-\d{2}-\d{2}$/

export function emptyTimeOffForm(openTime: string, closeTime: string): TimeOffForm {
  // Mặc định trọn ngày làm việc: chỉ cần chọn ngày
  return { startDate: '', startTime: openTime, endDate: '', endTime: closeTime, reason: '' }
}

export function validateTimeOff(form: TimeOffForm, stepMinutes: number): FormErrors<TimeOffForm> {
  const errors: FormErrors<TimeOffForm> = {}
  const stepMessage = `Giờ phải là bội số của ${stepMinutes} phút`

  const checkSide = (date: string, time: string, label: string): string | undefined => {
    if (!DATE.test(date)) return `Chưa chọn ngày ${label}`
    const minutes = toMinutes(time)
    if (minutes === null) return `Chưa chọn giờ ${label}`
    if (minutes % stepMinutes !== 0) return stepMessage
    return undefined
  }
  errors.startDate = checkSide(form.startDate, form.startTime, 'bắt đầu')
  errors.endDate = checkSide(form.endDate, form.endTime, 'kết thúc')

  // Cùng định dạng, đủ số 0 đầu -> so sánh chuỗi đúng thứ tự thời gian
  if (!errors.startDate && !errors.endDate && toDateTime(form.endDate, form.endTime) <= toDateTime(form.startDate, form.startTime)) {
    errors.endDate = 'Thời gian kết thúc phải sau thời gian bắt đầu'
  }
  if (form.reason.trim().length > TIME_OFF_REASON_MAX) {
    errors.reason = `Lý do tối đa ${TIME_OFF_REASON_MAX} ký tự`
  }

  // Bỏ các key không có lỗi để Object.keys(errors).length đúng
  for (const k of Object.keys(errors) as (keyof TimeOffForm)[]) {
    if (!errors[k]) delete errors[k]
  }
  return errors
}

// "2027-01-05" + "08:00" -> "2027-01-05T08:00:00". Không qua Date/toISOString: giữ nguyên giờ VN, không thêm Z.
function toDateTime(date: string, time: string): string {
  return `${date}T${time.slice(0, 5)}:00`
}

export function timeOffFormToRequest(form: TimeOffForm): TimeOffRequest {
  return {
    startAt: toDateTime(form.startDate, form.startTime),
    endAt: toDateTime(form.endDate, form.endTime),
    reason: form.reason.trim() || null,
  }
}

// Lỗi server theo trường của API (startAt / endAt / reason) -> ô tương ứng trên form
export function mapTimeOffServerErrors(fieldErrors: FieldErrors): FormErrors<TimeOffForm> {
  const errors: FormErrors<TimeOffForm> = {}
  if (fieldErrors.startAt) errors.startDate = fieldErrors.startAt
  if (fieldErrors.endAt) errors.endDate = fieldErrors.endAt
  if (fieldErrors.reason) errors.reason = fieldErrors.reason
  return errors
}

// "05/01/2027 08:00 – 12:00" (cùng ngày) hoặc "05/01/2027 08:00 – 07/01/2027 21:00"
export function formatTimeOffRange(t: Pick<TimeOff, 'startAt' | 'endAt'>): string {
  const start = formatDateTime(t.startAt)
  const end = formatDateTime(t.endAt)
  const sameDay = t.startAt.slice(0, 10) === t.endAt.slice(0, 10)
  return `${start} – ${sameDay ? end.slice(11) : end}`
}
