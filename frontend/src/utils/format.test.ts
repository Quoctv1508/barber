import { describe, expect, it } from 'vitest'
import { formatDateTime, formatDuration, formatVnd } from './format'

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

describe('formatVnd', () => {
  // Intl dùng khoảng trắng không ngắt (U+00A0) trước ₫ -> đổi về dấu cách thường để so sánh
  const plain = (s: string) => s.replace(/\s/g, ' ')

  it('định dạng tiền VND theo vi-VN, dấu chấm ngăn cách hàng nghìn', () => {
    expect(plain(formatVnd(100000))).toBe('100.000 ₫')
    expect(plain(formatVnd(1500000))).toBe('1.500.000 ₫')
  })

  it('giá 0 vẫn hiển thị', () => {
    expect(plain(formatVnd(0))).toBe('0 ₫')
  })
})

describe('formatDuration', () => {
  it('dưới 1 giờ chỉ hiện phút', () => {
    expect(formatDuration(15)).toBe('15 phút')
    expect(formatDuration(45)).toBe('45 phút')
  })

  it('tròn giờ không hiện phút', () => {
    expect(formatDuration(60)).toBe('1 giờ')
    expect(formatDuration(120)).toBe('2 giờ')
  })

  it('giờ lẻ hiện cả giờ và phút', () => {
    expect(formatDuration(90)).toBe('1 giờ 30 phút')
    expect(formatDuration(480)).toBe('8 giờ')
  })
})
