import type { UserCreateRequest, UserResponse } from '../types/auth'
import { request } from './api'

// Dùng /auth vì SecurityConfig đang permitAll("/api/auth/**").
// Nếu để /users/register thì Spring Security sẽ chặn (chưa đăng nhập).
const AUTH = '/auth'

export function registerUser(data: UserCreateRequest): Promise<UserResponse> {
  return request<UserResponse>(`${AUTH}/register`, {
    method: 'POST',
    body: JSON.stringify(data),
  })
}

// Sau này thêm:
// export function login(data: LoginRequest) { return request<LoginResponse>(`${AUTH}/login`, {...}) }
