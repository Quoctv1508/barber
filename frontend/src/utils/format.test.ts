import { describe, expect, it } from 'vitest'
import { formatDateTime } from './format'

describe('formatDateTime', () => {
  it('đổi chuỗi giờ VN từ server sang dd/MM/yyyy HH:mm', () => {
    expect(formatDateTime('2026-12-06T10:05:00')).toBe('06/12/2026 10:05')
  })

  it('giữ nguyên giờ, không đổi theo múi giờ trình duyệt', () => {
    // 23:30 giờ VN: nếu đi qua new Date() ở máy UTC sẽ dễ lệch sang ngày khác
    expect(formatDateTime('2026-12-31T23:30:00')).toBe('31/12/2026 23:30')
  })

  it('trả chuỗi rỗng khi không có giá trị', () => {
    expect(formatDateTime(null)).toBe('')
    expect(formatDateTime(undefined)).toBe('')
    expect(formatDateTime('')).toBe('')
  })

  it('giữ nguyên chuỗi sai định dạng', () => {
    expect(formatDateTime('không phải ngày')).toBe('không phải ngày')
  })
})
