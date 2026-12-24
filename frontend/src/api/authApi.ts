import type { LoginRequest, LoginResponse, UserCreateRequest, UserResponse } from '../types/auth'
import { clearSession, request, setAccessToken } from './api'

// Khớp @RequestMapping("/api/auth") trong AuthController.java.
// SecurityConfig permitAll("/api/auth/**") -> gọi được khi chưa đăng nhập.
const AUTH = '/auth'

export function registerUser(data: UserCreateRequest): Promise<UserResponse> {
  return request<UserResponse>(`${AUTH}/register`, {
    method: 'POST',
    body: JSON.stringify(data),
  })
}

// Thành công: access token giữ trong bộ nhớ, refresh token server đặt vào cookie HttpOnly.
export async function login(data: LoginRequest): Promise<LoginResponse> {
  const res = await request<LoginResponse>(`${AUTH}/login`, {
    method: 'POST',
    body: JSON.stringify(data),
  })
  setAccessToken(res.accessToken)
  return res
}

// Server xoá cookie refresh_token; frontend xoá access token.
// Lỗi mạng cũng vẫn xoá phiên phía frontend.
export async function logout(): Promise<void> {
  try {
    await request<void>(`${AUTH}/logout`, { method: 'POST' })
  } finally {
    clearSession()
  }
}
