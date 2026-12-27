import { describe, expect, it } from 'vitest'
import type { LoginForm, RegisterForm, UserUpdateForm } from '../types/auth'
import type { BarberForm } from '../types/barber'
import {
  validateBarberCreate,
  validateBarberUpdate,
  validateLogin,
  validateRegister,
  validateUserUpdate,
} from './validators'

// Các luật phải khớp backend: UserCreateRequest.java, LoginRequest.java, UserUpdateRequest.java,
// BarberCreateRequest.java, BarberUpdateRequest.java

describe('validateRegister', () => {
  const valid: RegisterForm = {
    fullName: 'Nguyễn Văn A',
    phone: '0912345678',
    email: '',
    password: 'secret1',
    confirmPassword: 'secret1',
  }

  it('form hợp lệ -> không có lỗi (email không bắt buộc)', () => {
    expect(validateRegister(valid)).toEqual({})
  })

  it('họ tên trống hoặc quá 100 ký tự -> lỗi', () => {
    expect(validateRegister({ ...valid, fullName: '   ' }).fullName).toBeDefined()
    expect(validateRegister({ ...valid, fullName: 'a'.repeat(101) }).fullName).toBeDefined()
    expect(validateRegister({ ...valid, fullName: 'a'.repeat(100) }).fullName).toBeUndefined()
  })

  it('số điện thoại phải gồm 10 số, bắt đầu bằng 0', () => {
    expect(validateRegister({ ...valid, phone: '912345678' }).phone).toBeDefined()
    expect(validateRegister({ ...valid, phone: '1912345678' }).phone).toBeDefined()
    expect(validateRegister({ ...valid, phone: '09123456789' }).phone).toBeDefined()
    expect(validateRegister({ ...valid, phone: '09123abc78' }).phone).toBeDefined()
  })

  it('email có nhập thì phải đúng định dạng', () => {
    expect(validateRegister({ ...valid, email: 'abc' }).email).toBeDefined()
    expect(validateRegister({ ...valid, email: 'a@b.vn' }).email).toBeUndefined()
  })

  it('mật khẩu 6-72 ký tự', () => {
    const pw = (p: string) => validateRegister({ ...valid, password: p, confirmPassword: p }).password
    expect(pw('12345')).toBeDefined()
    expect(pw('123456')).toBeUndefined()
    expect(pw('a'.repeat(72))).toBeUndefined()
    expect(pw('a'.repeat(73))).toBeDefined()
  })

  it('nhập lại mật khẩu không khớp -> lỗi', () => {
    expect(validateRegister({ ...valid, confirmPassword: 'other' }).confirmPassword).toBeDefined()
  })
})

describe('validateLogin', () => {
  const valid: LoginForm = { phone: '0912345678', password: 'x' }

  it('form hợp lệ -> không có lỗi (không kiểm tra độ dài mật khẩu)', () => {
    expect(validateLogin(valid)).toEqual({})
  })

  it('cho phép khoảng trắng hai đầu số điện thoại', () => {
    expect(validateLogin({ ...valid, phone: ' 0912345678 ' })).toEqual({})
  })

  it('thiếu số điện thoại / sai định dạng / thiếu mật khẩu -> lỗi', () => {
    expect(validateLogin({ ...valid, phone: '' }).phone).toBe('Vui lòng nhập số điện thoại')
    expect(validateLogin({ ...valid, phone: '123' }).phone).toBeDefined()
    expect(validateLogin({ ...valid, password: '' }).password).toBeDefined()
  })
})

describe('validateUserUpdate', () => {
  const valid: UserUpdateForm = { fullName: 'Trần Văn B', email: '', avatarUrl: '' }

  it('form hợp lệ -> không có lỗi (email, avatar không bắt buộc)', () => {
    expect(validateUserUpdate(valid)).toEqual({})
  })

  it('email sai định dạng hoặc quá 150 ký tự -> lỗi', () => {
    expect(validateUserUpdate({ ...valid, email: 'abc' }).email).toBeDefined()
    const longEmail = 'a'.repeat(145) + '@b.vn' // 150 ký tự
    expect(validateUserUpdate({ ...valid, email: longEmail }).email).toBeUndefined()
    expect(validateUserUpdate({ ...valid, email: 'a' + longEmail }).email).toBeDefined()
  })

  it('avatar phải là link http(s), tối đa 500 ký tự', () => {
    expect(validateUserUpdate({ ...valid, avatarUrl: 'ftp://x' }).avatarUrl).toBeDefined()
    expect(validateUserUpdate({ ...valid, avatarUrl: 'https://img.com/a.png' }).avatarUrl).toBeUndefined()
    const longUrl = 'https://' + 'a'.repeat(493) // 501 ký tự
    expect(validateUserUpdate({ ...valid, avatarUrl: longUrl }).avatarUrl).toBeDefined()
  })
})

describe('validateBarberCreate', () => {
  const valid: BarberForm = {
    fullName: 'Trần Văn Thợ',
    phone: '0987654321',
    email: '',
    password: 'secret1',
    avatarUrl: '',
    bio: '',
    experienceYears: '3',
  }

  it('form hợp lệ -> không có lỗi (email, avatar, giới thiệu không bắt buộc)', () => {
    expect(validateBarberCreate(valid)).toEqual({})
  })

  it('bắt buộc số điện thoại đúng định dạng và mật khẩu 6-72 ký tự', () => {
    const errors = validateBarberCreate({ ...valid, phone: '', password: '12345' })
    expect(errors.phone).toBeDefined()
    expect(errors.password).toBeDefined()
    expect(validateBarberCreate({ ...valid, password: 'a'.repeat(73) }).password).toBeDefined()
    expect(validateBarberCreate({ ...valid, password: 'a'.repeat(72) }).password).toBeUndefined()
  })

  it('họ tên, email, avatar dùng chung luật với sửa user', () => {
    const errors = validateBarberCreate({
      ...valid,
      fullName: ' ',
      email: 'abc',
      avatarUrl: 'ftp://x',
    })
    expect(errors.fullName).toBeDefined()
    expect(errors.email).toBeDefined()
    expect(errors.avatarUrl).toBeDefined()
  })

  it('số năm kinh nghiệm: số nguyên từ 0 đến 60', () => {
    const years = (v: string) => validateBarberCreate({ ...valid, experienceYears: v }).experienceYears
    expect(years('')).toBeDefined()
    expect(years('-1')).toBeDefined()
    expect(years('61')).toBeDefined()
    expect(years('2.5')).toBeDefined()
    expect(years('1e1')).toBeDefined()
    expect(years('0')).toBeUndefined()
    expect(years('60')).toBeUndefined()
  })

  it('giới thiệu tối đa 1000 ký tự (sau khi bỏ khoảng trắng hai đầu)', () => {
    expect(validateBarberCreate({ ...valid, bio: 'a'.repeat(1001) }).bio).toBeDefined()
    expect(validateBarberCreate({ ...valid, bio: 'a'.repeat(1000) }).bio).toBeUndefined()
    expect(validateBarberCreate({ ...valid, bio: ` ${'a'.repeat(1000)} ` }).bio).toBeUndefined()
  })
})

describe('validateBarberUpdate', () => {
  const valid: BarberForm = {
    fullName: 'Trần Văn Thợ',
    phone: '0987654321',
    email: 'tho@example.com',
    password: '',
    avatarUrl: 'https://example.com/a.jpg',
    bio: 'Chuyên fade',
    experienceYears: '5',
  }

  it('không kiểm tra số điện thoại và mật khẩu (không sửa qua API này)', () => {
    expect(validateBarberUpdate({ ...valid, phone: '', password: '' })).toEqual({})
  })

  it('vẫn kiểm tra số năm kinh nghiệm và họ tên', () => {
    const errors = validateBarberUpdate({ ...valid, fullName: '', experienceYears: '100' })
    expect(errors.fullName).toBeDefined()
    expect(errors.experienceYears).toBeDefined()
  })
})
