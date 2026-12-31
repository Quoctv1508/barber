import { describe, expect, it } from 'vitest'
import type { WorkingHoursResponse } from '../types/schedule'
import {
  copyDayTo,
  fromMinutes,
  fromResponse,
  isSameSchedule,
  mapServerErrors,
  suggestShift,
  timeOptions,
  toMinutes,
  toRequest,
  totalMinutes,
  validateShifts,
  type ShiftDraft,
} from './schedule'

// Giống chi nhánh mặc định (V3) và booking.slot-step
const LIMITS = { openTime: '08:00', closeTime: '21:00', stepMinutes: 15 }

function shift(key: string, dayOfWeek: number, startTime: string, endTime: string): ShiftDraft {
  return { key, dayOfWeek, startTime, endTime }
}

describe('toMinutes / fromMinutes', () => {
  it('đổi qua lại giữa "HH:mm" và số phút', () => {
    expect(toMinutes('09:30')).toBe(570)
    expect(toMinutes('09:30:00')).toBe(570)
    expect(fromMinutes(570)).toBe('09:30')
    expect(fromMinutes(0)).toBe('00:00')
  })

  it('chuỗi rỗng hoặc sai trả null', () => {
    expect(toMinutes('')).toBeNull()
    expect(toMinutes('9h')).toBeNull()
    expect(toMinutes('25:00')).toBeNull()
  })
})

describe('validateShifts', () => {
  it('ca hợp lệ, hai ca chạm nhau 12:00 và cùng giờ ở ngày khác không lỗi', () => {
    const errors = validateShifts(
      [shift('a', 1, '08:00', '12:00'), shift('b', 1, '12:00', '21:00'), shift('c', 2, '08:00', '12:00')],
      LIMITS,
    )
    expect(errors).toEqual({})
  })

  it('thiếu giờ', () => {
    expect(validateShifts([shift('a', 1, '', '')], LIMITS)).toEqual({
      a: { startTime: 'Chưa nhập giờ bắt đầu', endTime: 'Chưa nhập giờ kết thúc' },
    })
  })

  it('giờ kết thúc không sau giờ bắt đầu', () => {
    expect(validateShifts([shift('a', 1, '10:00', '10:00')], LIMITS).a?.endTime).toBe(
      'Giờ kết thúc phải sau giờ bắt đầu',
    )
  })

  it('ngoài giờ mở cửa', () => {
    const errors = validateShifts([shift('a', 1, '07:45', '12:00'), shift('b', 2, '18:00', '21:15')], LIMITS)
    expect(errors.a?.startTime).toBe('Ca làm phải nằm trong giờ mở cửa 08:00–21:00')
    expect(errors.b?.endTime).toBe('Ca làm phải nằm trong giờ mở cửa 08:00–21:00')
  })

  it('không phải bội số bước slot', () => {
    const errors = validateShifts([shift('a', 1, '09:10', '11:50')], LIMITS)
    expect(errors.a).toEqual({
      startTime: 'Giờ phải là bội số của 15 phút',
      endTime: 'Giờ phải là bội số của 15 phút',
    })
  })

  it('chồng ca cùng ngày: báo ở ca bắt đầu sau, kể cả khi bị ca dài bao trùm', () => {
    const errors = validateShifts(
      [shift('long', 4, '09:00', '17:00'), shift('x', 4, '10:00', '11:00'), shift('y', 4, '12:00', '13:00')],
      LIMITS,
    )
    expect(Object.keys(errors).sort()).toEqual(['x', 'y'])
    expect(errors.y?.startTime).toBe('Trùng giờ với ca 09:00–17:00 cùng ngày')
  })
})

describe('toRequest / mapServerErrors', () => {
  it('sắp theo ngày rồi giờ, keys khớp vị trí trong body', () => {
    const { body, keys } = toRequest([
      shift('b', 2, '14:00', '18:00'),
      shift('a', 1, '09:00', '12:00'),
      shift('c', 2, '08:00', '12:00'),
    ])
    expect(body.shifts.map((s) => `${s.dayOfWeek} ${s.startTime}`)).toEqual(['1 09:00', '2 08:00', '2 14:00'])
    expect(keys).toEqual(['a', 'c', 'b'])
  })

  it('bỏ phần giây nếu trình duyệt trả kèm', () => {
    expect(toRequest([shift('a', 1, '09:00:00', '12:00:00')]).body.shifts[0]).toEqual({
      dayOfWeek: 1,
      startTime: '09:00',
      endTime: '12:00',
    })
  })

  it('gắn lỗi server về đúng ca theo vị trí, lỗi khác gom riêng', () => {
    const { byShift, other } = mapServerErrors(
      {
        'shifts[1].startTime': 'Trùng giờ',
        'shifts[0].endTime': 'Ngoài giờ',
        'shifts[0].dayOfWeek': 'Ngày sai',
        shifts: 'Tối đa 50 ca mỗi tuần',
      },
      ['a', 'b'],
    )
    expect(byShift).toEqual({ a: { endTime: 'Ngoài giờ' }, b: { startTime: 'Trùng giờ' } })
    expect(other).toEqual(['Ngày sai', 'Tối đa 50 ca mỗi tuần'])
  })
})

describe('isSameSchedule', () => {
  it('chỉ so nội dung, không so key hay thứ tự nhập', () => {
    const saved = [shift('s1', 1, '09:00', '12:00'), shift('s2', 2, '09:00', '12:00')]
    expect(isSameSchedule(saved, [shift('n1', 2, '09:00', '12:00'), shift('n2', 1, '09:00', '12:00')])).toBe(true)
    expect(isSameSchedule(saved, [shift('s1', 1, '09:00', '12:30'), saved[1]])).toBe(false)
  })
})

describe('suggestShift', () => {
  it('ngày trống: bắt đầu từ giờ mở cửa, dài 4 giờ', () => {
    expect(suggestShift([], LIMITS)).toEqual({ startTime: '08:00', endTime: '12:00' })
  })

  it('nối tiếp ca kết thúc muộn nhất, cắt ở giờ đóng cửa', () => {
    expect(suggestShift([shift('a', 1, '08:00', '18:00')], LIMITS)).toEqual({ startTime: '18:00', endTime: '21:00' })
  })

  it('ngày đã kín tới giờ đóng cửa thì không gợi ý', () => {
    expect(suggestShift([shift('a', 1, '08:00', '21:00')], LIMITS)).toBeNull()
  })
})

describe('copyDayTo', () => {
  it('thay ca của các ngày đích bằng bản sao, giữ ngày khác và key không trùng', () => {
    const result = copyDayTo(
      [shift('a', 1, '09:00', '12:00'), shift('b', 1, '14:00', '18:00'), shift('c', 2, '10:00', '11:00'), shift('d', 3, '08:00', '09:00')],
      1,
      [1, 2],
    )
    expect(result.filter((s) => s.dayOfWeek === 2).map((s) => `${s.startTime}-${s.endTime}`)).toEqual([
      '09:00-12:00',
      '14:00-18:00',
    ])
    expect(result.find((s) => s.key === 'c')).toBeUndefined()
    expect(result.find((s) => s.key === 'd')).toBeDefined()
    expect(new Set(result.map((s) => s.key)).size).toBe(result.length)
  })
})

describe('fromResponse / totalMinutes', () => {
  it('đọc ca từ server và cộng tổng thời gian các ca hợp lệ', () => {
    const res: WorkingHoursResponse = {
      barberId: 5,
      openTime: '08:00',
      closeTime: '21:00',
      stepMinutes: 15,
      shifts: [
        { id: 1, dayOfWeek: 1, startTime: '09:00', endTime: '12:00' },
        { id: 2, dayOfWeek: 1, startTime: '13:00', endTime: '17:30' },
      ],
    }
    const drafts = fromResponse(res)
    expect(drafts.map((d) => d.key)).toEqual(['saved-1', 'saved-2'])
    expect(totalMinutes([...drafts, shift('bad', 2, '10:00', '09:00')])).toBe(450)
  })
})

describe('timeOptions', () => {
  it('các mốc theo bước slot từ giờ mở cửa tới giờ đóng cửa, gồm cả hai đầu', () => {
    const options = timeOptions('08:00', '21:00', 15)
    expect(options[0]).toBe('08:00')
    expect(options[1]).toBe('08:15')
    expect(options.at(-1)).toBe('21:00')
    expect(options).toHaveLength(53) // 13 giờ x 4 + 1
    expect(options.every((t) => Number(t.slice(3)) % 15 === 0)).toBe(true)
  })

  it('giờ mở cửa lẻ thì bắt đầu từ mốc kế tiếp', () => {
    expect(timeOptions('08:10', '09:00', 15)).toEqual(['08:15', '08:30', '08:45', '09:00'])
  })
})
