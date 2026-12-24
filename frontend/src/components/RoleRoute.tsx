import { Outlet } from 'react-router-dom'
import { useAuth } from '../auth/authContext'
import ForbiddenPage from '../pages/ForbiddenPage'
import type { Role } from '../types/auth'

type RoleRouteProps = { allow: Role[] }

// Đặt BÊN TRONG ProtectedRoute (lúc này chắc chắn đã đăng nhập).
// Sai vai trò -> hiện trang 403 ngay tại URL đó (không chuyển trang).
// Đây chỉ là lớp giao diện: backend vẫn tự chặn bằng SecurityConfig (trả 403).
function RoleRoute({ allow }: RoleRouteProps) {
  const { user } = useAuth()
  if (!user || !allow.includes(user.role)) return <ForbiddenPage />
  return <Outlet />
}

export default RoleRoute
