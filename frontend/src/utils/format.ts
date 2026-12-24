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
