import { Link } from 'react-router-dom'
import { useAuth } from '../auth/authContext'
import { PATHS } from '../auth/paths'
import AuthLayout from '../components/AuthLayout'
import LogoutButton from '../components/LogoutButton'
import type { Role } from '../types/auth'

const ROLE_LABEL: Record<Role, string> = {
  CUSTOMER: 'Khách hàng',
  BARBER: 'Thợ cắt tóc',
  ADMIN: 'Quản trị viên',
}

// Trang của khách / thợ sau khi đăng nhập. Chức năng đặt lịch, lịch làm việc thêm sau.
function HomePage() {
  const { user } = useAuth()
  if (!user) return null // ProtectedRoute đã chặn

  return (
    <AuthLayout title={`Xin chào, ${user.fullName}`}>
      <p className="text-center mb-4">
        <span className="badge text-bg-secondary">{ROLE_LABEL[user.role]}</span>
      </p>
      <p className="text-center text-muted">
        {user.role === 'BARBER'
          ? 'Trang xem lịch làm việc đang được xây dựng.'
          : 'Chức năng đặt lịch cắt tóc đang được xây dựng.'}
      </p>
      <div className="d-grid gap-2 mt-4">
        {user.role === 'ADMIN' && (
          <Link to={PATHS.adminDashboard} className="btn btn-dark">
            Vào trang quản trị
          </Link>
        )}
        <LogoutButton className="btn btn-outline-secondary" />
      </div>
    </AuthLayout>
  )
}

export default HomePage
