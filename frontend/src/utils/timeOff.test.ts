import { describe, expect, it } from 'vitest'
import type { TimeOffForm } from '../types/schedule'
import {
  emptyTimeOffForm,
  formatTimeOffRange,
  mapTimeOffServerErrors,
  timeOffFormToRequest,
  validateTimeOff,
} from './timeOff'

function form(start: string, end: string, reason = ''): TimeOffForm {
  const [startDate = '', startTime = ''] = start.split(' ')
  const [endDate = '', endTime = ''] = end.split(' ')
  return { startDate, startTime, endDate, endTime, reason }
}

describe('emptyTimeOffForm', () => {
  it('mặc định giờ mở cửa tới giờ đóng cửa, chưa chọn ngày', () => {
    expect(emptyTimeOffForm('08:00', '21:00')).toEqual({
      startDate: '',
      startTime: '08:00',
      endDate: '',
      endTime: '21:00',
      reason: '',
    })
  })
})

describe('validateTimeOff', () => {
  it('khoảng hợp lệ (kể cả kéo dài nhiều ngày) không lỗi', () => {
    expect(validateTimeOff(form('2027-01-05 08:00', '2027-01-07 21:00'), 15)).toEqual({})
  })

  it('chưa chọn ngày / giờ', () => {
    expect(validateTimeOff(form('', '2027-01-05'), 15)).toEqual({
      startDate: 'Chưa chọn ngày bắt đầu',
      endDate: 'Chưa chọn giờ kết thúc',
    })
  })

  it('kết thúc không sau bắt đầu, so đúng cả khi khác ngày', () => {
    expect(validateTimeOff(form('2027-01-05 12:00', '2027-01-05 12:00'), 15).endDate).toBe(
      'Thời gian kết thúc phải sau thời gian bắt đầu',
    )
    expect(validateTimeOff(form('2027-01-06 08:00', '2027-01-05 21:00'), 15).endDate).toBe(
      'Thời gian kết thúc phải sau thời gian bắt đầu',
    )
  })

  it('giờ không đúng bước slot', () => {
    expect(validateTimeOff(form('2027-01-05 08:10', '2027-01-05 12:05'), 15)).toEqual({
      startDate: 'Giờ phải là bội số của 15 phút',
      endDate: 'Giờ phải là bội số của 15 phút',
    })
  })

  it('lý do quá dài', () => {
    expect(validateTimeOff(form('2027-01-05 08:00', '2027-01-05 12:00', 'a'.repeat(256)), 15).reason).toBe(
      'Lý do tối đa 255 ký tự',
    )
  })
})

describe('timeOffFormToRequest', () => {
  it('ghép ngày giờ, thêm giây, không đổi múi giờ, lý do trống -> null', () => {
    expect(timeOffFormToRequest(form('2027-01-05 08:00', '2027-01-07 21:00', '   '))).toEqual({
      startAt: '2027-01-05T08:00:00',
      endAt: '2027-01-07T21:00:00',
      reason: null,
    })
  })

  it('bỏ khoảng trắng hai đầu của lý do', () => {
    expect(timeOffFormToRequest(form('2027-01-05 08:00', '2027-01-05 12:00', '  Về quê ')).reason).toBe('Về quê')
  })
})

describe('mapTimeOffServerErrors', () => {
  it('lỗi server startAt / endAt hiện ở dòng Từ / Đến', () => {
    expect(
      mapTimeOffServerErrors({ startAt: 'Trùng với khoảng nghỉ khác', endAt: 'Đã kết thúc', reason: 'Quá dài' }),
    ).toEqual({ startDate: 'Trùng với khoảng nghỉ khác', endDate: 'Đã kết thúc', reason: 'Quá dài' })
  })
})

describe('formatTimeOffRange', () => {
  it('cùng ngày chỉ ghi giờ kết thúc', () => {
    expect(formatTimeOffRange({ startAt: '2027-01-05T08:00:00', endAt: '2027-01-05T12:00:00' })).toBe(
      '05/01/2027 08:00 – 12:00',
    )
  })

  it('khác ngày ghi đủ ngày giờ kết thúc', () => {
    expect(formatTimeOffRange({ startAt: '2027-01-05T08:00:00', endAt: '2027-01-07T21:00:00' })).toBe(
      '05/01/2027 08:00 – 07/01/2027 21:00',
    )
  })
})
