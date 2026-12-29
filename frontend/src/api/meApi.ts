import type { UserResponse, UserUpdateRequest } from '../types/auth'
import { request } from './api'

// Khớp MeController.java: hồ sơ của chính người đang đăng nhập (mọi vai trò).
// Server lấy id từ JWT nên không truyền id.
const ME = '/me'

export function getMe(): Promise<UserResponse> {
  return request<UserResponse>(ME)
}

export function updateMe(data: UserUpdateRequest): Promise<UserResponse> {
  return request<UserResponse>(ME, {
    method: 'PUT',
    body: JSON.stringify(data),
  })
}
