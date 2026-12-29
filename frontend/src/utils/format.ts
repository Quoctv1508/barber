// ---------------------------------------------------------------------------
// Format dữ liệu để hiển thị. Không chứa logic nghiệp vụ.
// ---------------------------------------------------------------------------

const DATE_TIME_REGEX = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})/

// "2026-12-06T10:00:00" (giờ VN từ server) -> "06/12/2026 10:00".
// Tách chuỗi trực tiếp, không qua new Date(): chuỗi không có "Z" nên Date sẽ hiểu
// theo múi giờ của trình duyệt, máy đặt múi giờ khác VN sẽ hiển thị sai giờ.
export function formatDateTime(value: string | null | undefined): string {
  if (!value) return ''
  const m = DATE_TIME_REGEX.exec(value)
  if (!m) return value
  const [, year, month, day, hour, minute] = m
  return `${day}/${month}/${year} ${hour}:${minute}`
}

// Tạo 1 lần, dùng lại (tạo Intl.NumberFormat mỗi lần gọi khá tốn)
const VND = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' })

// 100000 -> "100.000 ₫". Tiền là số nguyên VND (CLAUDE.md), không làm tròn ở đây.
export function formatVnd(value: number): string {
  return VND.format(value)
}

// 30 -> "30 phút", 60 -> "1 giờ", 90 -> "1 giờ 30 phút"
export function formatDuration(minutes: number): string {
  const h = Math.floor(minutes / 60)
  const m = minutes % 60
  if (h === 0) return `${m} phút`
  return m === 0 ? `${h} giờ` : `${h} giờ ${m} phút`
}
