import { describe, expect, it } from 'vitest'
import type { UserResponse } from '../types/auth'
import { userFormToRequest, userToForm } from './userForm'

const user: UserResponse = {
  id: 7,
  fullName: 'Tran Van B',
  phone: '0912345678',
  email: null,
  role: 'CUSTOMER',
  avatarUrl: null,
  active: true,
  createdAt: '2026-12-06T10:00:00',
  updatedAt: '2026-12-06T10:00:00',
}

describe('userToForm', () => {
  it('null từ server thành ô trống, không lấy phone / role', () => {
    expect(userToForm(user)).toEqual({ fullName: 'Tran Van B', email: '', avatarUrl: '' })
  })

  it('giữ nguyên email và ảnh đã có', () => {
    const form = userToForm({ ...user, email: 'b@mail.com', avatarUrl: 'https://img.com/a.png' })
    expect(form.email).toBe('b@mail.com')
    expect(form.avatarUrl).toBe('https://img.com/a.png')
  })
})

describe('userFormToRequest', () => {
  it('bỏ khoảng trắng hai đầu', () => {
    expect(
      userFormToRequest({ fullName: '  Tran Van B ', email: ' b@mail.com ', avatarUrl: ' https://img.com/a.png ' }),
    ).toEqual({ fullName: 'Tran Van B', email: 'b@mail.com', avatarUrl: 'https://img.com/a.png' })
  })

  it('ô trống hoặc chỉ có khoảng trắng gửi null để server xoá giá trị cũ', () => {
    expect(userFormToRequest({ fullName: 'B', email: '   ', avatarUrl: '' })).toEqual({
      fullName: 'B',
      email: null,
      avatarUrl: null,
    })
  })
})
