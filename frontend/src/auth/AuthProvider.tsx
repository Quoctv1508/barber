import type { ReactNode } from 'react'
import { useCallback, useEffect, useMemo, useState } from 'react'
import { restoreSession, setOnSessionExpired } from '../api/api'
import { login as loginApi, logout as logoutApi } from '../api/authApi'
import type { LoginRequest, UserResponse } from '../types/auth'
import { AuthContext } from './authContext'

// Giữ user đang đăng nhập cho cả app. Bọc ngoài RouterProvider trong App.tsx.
function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserResponse | null>(null)
  const [initializing, setInitializing] = useState(true)

  useEffect(() => {
    let ignore = false
    // F5 làm mất access token trong bộ nhớ -> đổi cookie refresh_token lấy phiên mới
    restoreSession().then((session) => {
      if (ignore) return
      setUser(session?.user ?? null)
      setInitializing(false)
    })
    // Refresh thất bại giữa chừng (hết 7 ngày, tài khoản bị khoá...) -> đăng xuất
    setOnSessionExpired(() => setUser(null))
    return () => {
      ignore = true
      setOnSessionExpired(null)
    }
  }, [])

  const login = useCallback(async (data: LoginRequest) => {
    const res = await loginApi(data)
    setUser(res.user)
    return res.user
  }, [])

  const logout = useCallback(async () => {
    try {
      await logoutApi()
    } finally {
      setUser(null) // server lỗi thì phía frontend vẫn đăng xuất
    }
  }, [])

  const setCurrentUser = useCallback((updated: UserResponse) => setUser(updated), [])

  const value = useMemo(
    () => ({ user, initializing, login, logout, setCurrentUser }),
    [user, initializing, login, logout, setCurrentUser],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export default AuthProvider
