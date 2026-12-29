import { createContext, useContext } from 'react'
import type { LoginRequest, UserResponse } from '../types/auth'

// ---------------------------------------------------------------------------
// Context = "biến toàn cục" của React: component nào cũng đọc được user đang đăng nhập
// mà không phải truyền props qua từng tầng. Provider nằm ở AuthProvider.tsx.
// ---------------------------------------------------------------------------
export type AuthContextValue = {
  user: UserResponse | null
  // true trong lúc app vừa mở và đang hỏi server "còn phiên không?" (refresh từ cookie)
  initializing: boolean
  login: (data: LoginRequest) => Promise<UserResponse>
  logout: () => Promise<void>
  // Thay user đang giữ bằng dữ liệu mới từ server (sau khi tự sửa hồ sơ) -> menu đổi tên / ảnh ngay
  setCurrentUser: (user: UserResponse) => void
}

export const AuthContext = createContext<AuthContextValue | null>(null)

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth phải được dùng bên trong <AuthProvider>')
  return ctx
}
