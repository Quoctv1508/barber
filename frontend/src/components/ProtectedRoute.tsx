import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../auth/authContext'
import PageSpinner from './PageSpinner'

// Bọc các trang cần đăng nhập. Chưa đăng nhập -> chuyển sang /login,
// kèm state.from để đăng nhập xong quay lại đúng trang đang định vào.
function ProtectedRoute() {
  const { user, initializing } = useAuth()
  const location = useLocation()

  // Chưa biết còn phiên hay không -> chờ, tránh đá về /login rồi lại nhảy vào
  if (initializing) return <PageSpinner />

  if (!user) {
    return <Navigate to="/login" replace state={{ from: location }} />
  }
  return <Outlet />
}

export default ProtectedRoute
