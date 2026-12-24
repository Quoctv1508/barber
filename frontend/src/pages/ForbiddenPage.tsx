import { Link } from 'react-router-dom'
import { useAuth } from '../auth/authContext'
import { homePathFor } from '../auth/paths'
import AuthLayout from '../components/AuthLayout'
import LogoutButton from '../components/LogoutButton'

// Hiện khi đã đăng nhập nhưng vai trò không được vào trang (vd khách mở /admin/...)
function ForbiddenPage() {
  const { user } = useAuth()

  return (
    <AuthLayout title="403 - Không có quyền truy cập">
      <p className="text-center text-muted">
        Tài khoản <strong>{user?.fullName}</strong> không có quyền xem trang này.
        {' '}Nếu bạn là quản trị viên, hãy đăng nhập bằng tài khoản quản trị.
      </p>
      <div className="d-grid gap-2 mt-4">
        {user && (
          <Link to={homePathFor(user.role)} className="btn btn-dark">
            Về trang của tôi
          </Link>
        )}
        <LogoutButton className="btn btn-outline-secondary" />
      </div>
    </AuthLayout>
  )
}

export default ForbiddenPage
