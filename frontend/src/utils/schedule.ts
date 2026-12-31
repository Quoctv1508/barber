import type { WorkingHoursRequest, WorkingHoursResponse } from '../types/schedule'

// ---------------------------------------------------------------------------
// Xử lý lịch làm tuần trên form (không gọi API). Luật kiểm tra giống server (DATABASE.md mục 4.7)
// để báo lỗi ngay; server vẫn kiểm tra lại khi lưu.
// ---------------------------------------------------------------------------

// 1 = Thứ 2 … 7 = Chủ nhật, khớp backend (Date.getDay() của JS thì CN = 0)
export const DAYS: ReadonlyArray<{ value: number; label: string }> = [
  { value: 1, label: 'Thứ 2' },
  { value: 2, label: 'Thứ 3' },
  { value: 3, label: 'Thứ 4' },
  { value: 4, label: 'Thứ 5' },
  { value: 5, label: 'Thứ 6' },
  { value: 6, label: 'Thứ 7' },
  { value: 7, label: 'Chủ nhật' },
]

// Một ca trên form. key chỉ dùng ở frontend (React key, gắn lỗi), không gửi server.
export type ShiftDraft = {
  key: string
  dayOfWeek: number
  startTime: string // "HH:mm", '' khi chưa nhập
  endTime: string
}

export type ShiftField = 'startTime' | 'endTime'
// Lỗi theo key của ca
export type ShiftErrors = Record<string, Partial<Record<ShiftField, string>>>

export type ScheduleLimits = Pick<WorkingHoursResponse, 'openTime' | 'closeTime' | 'stepMinutes'>

const DEFAULT_SHIFT_MINUTES = 4 * 60 // ca mới: dài 4 giờ, cắt bớt nếu quá giờ đóng cửa

let keySeq = 0
export function newShiftKey(): string {
  keySeq += 1
  return `new-${keySeq}`
}

// "09:30" -> 570. Chuỗi sai -> null. Nhận cả "09:30:00" (một số trình duyệt trả kèm giây).
export function toMinutes(time: string): number | null {
  const m = /^(\d{2}):(\d{2})(?::\d{2})?$/.exec(time)
  if (!m) return null
  const h = Number(m[1])
  const min = Number(m[2])
  if (h > 23 || min > 59) return null
  return h * 60 + min
}

// 570 -> "09:30"
export function fromMinutes(minutes: number): string {
  const h = Math.floor(minutes / 60)
  const m = minutes % 60
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`
}

// Các mốc giờ từ giờ mở cửa tới giờ đóng cửa theo bước slot: ('08:00', '09:00', 15) -> 08:00, 08:15 ... 09:00
export function timeOptions(openTime: string, closeTime: string, stepMinutes: number): string[] {
  const open = toMinutes(openTime)
  const close = toMinutes(closeTime)
  if (open === null || close === null || stepMinutes <= 0) return []
  const first = Math.ceil(open / stepMinutes) * stepMinutes
  const result: string[] = []
  for (let t = first; t <= close; t += stepMinutes) result.push(fromMinutes(t))
  return result
}

const range = (start: string, end: string) => `${start.slice(0, 5)}–${end.slice(0, 5)}`

export function fromResponse(res: WorkingHoursResponse): ShiftDraft[] {
  return res.shifts.map((s) => ({
    key: `saved-${s.id}`,
    dayOfWeek: s.dayOfWeek,
    startTime: s.startTime,
    endTime: s.endTime,
  }))
}

// Sắp theo ngày rồi giờ bắt đầu (ca chưa nhập giờ xếp cuối ngày)
function sortShifts(shifts: ShiftDraft[]): ShiftDraft[] {
  const start = (s: ShiftDraft) => toMinutes(s.startTime) ?? Number.MAX_SAFE_INTEGER
  return [...shifts].sort((a, b) => a.dayOfWeek - b.dayOfWeek || start(a) - start(b))
}

/**
 * Form -> body PUT. Trả kèm keys[i] = key của ca thứ i trong body,
 * để gắn lỗi server "shifts[i].endTime" về đúng ca trên màn hình.
 */
export function toRequest(shifts: ShiftDraft[]): { body: WorkingHoursRequest; keys: string[] } {
  const sorted = sortShifts(shifts)
  return {
    body: {
      shifts: sorted.map((s) => ({
        dayOfWeek: s.dayOfWeek,
        startTime: s.startTime.slice(0, 5),
        endTime: s.endTime.slice(0, 5),
      })),
    },
    keys: sorted.map((s) => s.key),
  }
}

// Có khác lịch đã lưu không (so theo nội dung, không theo key hay thứ tự nhập)
export function isSameSchedule(a: ShiftDraft[], b: ShiftDraft[]): boolean {
  return JSON.stringify(toRequest(a).body) === JSON.stringify(toRequest(b).body)
}

export function validateShifts(shifts: ShiftDraft[], limits: ScheduleLimits): ShiftErrors {
  const errors: ShiftErrors = {}
  const put = (key: string, field: ShiftField, message: string) => {
    errors[key] ??= {}
    errors[key][field] ??= message // giữ lỗi đầu tiên của mỗi ô
  }

  const open = toMinutes(limits.openTime) ?? 0
  const close = toMinutes(limits.closeTime) ?? 24 * 60
  const openHours = range(limits.openTime, limits.closeTime)
  const stepMessage = `Giờ phải là bội số của ${limits.stepMinutes} phút`
  const valid: { key: string; day: number; start: number; end: number; label: string }[] = []

  for (const s of shifts) {
    const start = toMinutes(s.startTime)
    const end = toMinutes(s.endTime)
    if (start === null) put(s.key, 'startTime', 'Chưa nhập giờ bắt đầu')
    if (end === null) put(s.key, 'endTime', 'Chưa nhập giờ kết thúc')
    if (start === null || end === null) continue

    if (end <= start) put(s.key, 'endTime', 'Giờ kết thúc phải sau giờ bắt đầu')
    if (start < open) put(s.key, 'startTime', `Ca làm phải nằm trong giờ mở cửa ${openHours}`)
    if (end > close) put(s.key, 'endTime', `Ca làm phải nằm trong giờ mở cửa ${openHours}`)
    if (start % limits.stepMinutes !== 0) put(s.key, 'startTime', stepMessage)
    if (end % limits.stepMinutes !== 0) put(s.key, 'endTime', stepMessage)

    if (end > start) valid.push({ key: s.key, day: s.dayOfWeek, start, end, label: range(s.startTime, s.endTime) })
  }

  // Ca cùng ngày không chồng nhau. Ca kết thúc 12:00 và ca bắt đầu 12:00 không tính là chồng.
  valid.sort((a, b) => a.day - b.day || a.start - b.start)
  let latest: (typeof valid)[number] | null = null // ca kết thúc muộn nhất đã duyệt trong ngày
  for (const cur of valid) {
    if (latest && latest.day === cur.day) {
      if (cur.start < latest.end) put(cur.key, 'startTime', `Trùng giờ với ca ${latest.label} cùng ngày`)
      if (cur.end > latest.end) latest = cur
    } else {
      latest = cur
    }
  }

  return errors
}

/**
 * fieldErrors của server ("shifts[1].startTime") -> lỗi theo key của ca.
 * Lỗi không gắn được vào ô giờ (vd "shifts", "shifts[0].dayOfWeek") trả ở `other` để hiện chung.
 */
export function mapServerErrors(
  fieldErrors: Record<string, string>,
  keys: string[],
): { byShift: ShiftErrors; other: string[] } {
  const byShift: ShiftErrors = {}
  const other: string[] = []
  for (const [field, message] of Object.entries(fieldErrors)) {
    const m = /^shifts\[(\d+)\]\.(startTime|endTime)$/.exec(field)
    const key = m ? keys[Number(m[1])] : undefined
    if (m && key) {
      byShift[key] ??= {}
      byShift[key][m[2] as ShiftField] = message
    } else {
      other.push(message)
    }
  }
  return { byShift, other }
}

// Giờ gợi ý cho ca mới của 1 ngày: nối tiếp ca kết thúc muộn nhất, dài tối đa 4 giờ.
// Ngày đã kín tới giờ đóng cửa -> null (không thêm được).
export function suggestShift(dayShifts: ShiftDraft[], limits: ScheduleLimits): { startTime: string; endTime: string } | null {
  const open = toMinutes(limits.openTime) ?? 0
  const close = toMinutes(limits.closeTime) ?? 24 * 60
  const lastEnd = Math.max(open, ...dayShifts.map((s) => toMinutes(s.endTime) ?? open))
  // Làm tròn lên bước slot (ca cũ có thể đang nhập dở, giờ lẻ)
  const start = Math.ceil(lastEnd / limits.stepMinutes) * limits.stepMinutes
  if (start + limits.stepMinutes > close) return null
  const end = Math.min(start + DEFAULT_SHIFT_MINUTES, close)
  return { startTime: fromMinutes(start), endTime: fromMinutes(end) }
}

// Chép các ca của ngày `fromDay` sang `toDays` (ca cũ của các ngày đích bị thay)
export function copyDayTo(shifts: ShiftDraft[], fromDay: number, toDays: number[]): ShiftDraft[] {
  const targets = new Set(toDays.filter((d) => d !== fromDay))
  const source = shifts.filter((s) => s.dayOfWeek === fromDay)
  const kept = shifts.filter((s) => !targets.has(s.dayOfWeek))
  const copies = [...targets].flatMap((day) =>
    source.map((s) => ({ ...s, key: newShiftKey(), dayOfWeek: day })),
  )
  return [...kept, ...copies]
}

// Tổng số giờ làm trong tuần của các ca hợp lệ, vd "52 giờ 30 phút" -> dùng formatDuration
export function totalMinutes(shifts: ShiftDraft[]): number {
  return shifts.reduce((sum, s) => {
    const start = toMinutes(s.startTime)
    const end = toMinutes(s.endTime)
    return start !== null && end !== null && end > start ? sum + end - start : sum
  }, 0)
}
