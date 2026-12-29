import { Link } from 'react-router-dom'
import { useAuth } from '../auth/authContext'
import { PATHS } from '../auth/paths'
import type { Role } from '../types/auth'

const ROLE_LABEL: Record<Role, string> = {
  CUSTOMER: 'Khách hàng',
  BARBER: 'Thợ cắt tóc',
  ADMIN: 'Quản trị viên',
}

type QuickLink = { to: string; title: string; description: string }

// Trang chào sau khi đăng nhập. Số liệu (lịch hẹn, doanh thu...) thêm khi có API.
function DashboardPage() {
  const { user } = useAuth()
  if (!user) return null // ProtectedRoute đã chặn, dòng này chỉ để TypeScript yên tâm

  const links: QuickLink[] = [
    {
      to: PATHS.adminUserEdit(user.id),
      title: 'Hồ sơ của tôi',
      description: 'Cập nhật họ tên, email, ảnh đại diện',
    },
    {
      to: PATHS.adminUsers,
      title: 'Người dùng',
      description: 'Xem danh sách tài khoản',
    },{
      to: PATHS.adminBarbers,
      title: 'Thợ',
      description: 'Xem danh sách thợ cắt tóc',
    },
    {
      to: PATHS.adminServices,
      title: 'Dịch vụ',
      description: 'Giá, thời lượng, tắt hoặc bật dịch vụ',
    },
  ]

  return (
    <>
      <div className="d-flex align-items-center gap-3 mb-4">
        {user.avatarUrl && (
          <img
            src={user.avatarUrl}
            alt=""
            width={56}
            height={56}
            className="rounded-circle object-fit-cover"
          />
        )}
        <div>
          <h1 className="h3 mb-1">Xin chào, {user.fullName}</h1>
          <span className="badge text-bg-secondary">{ROLE_LABEL[user.role]}</span>
        </div>
      </div>

      <div className="row g-3">
        {links.map((link) => (
          <div className="col-sm-6 col-lg-4" key={link.to}>
            <Link to={link.to} className="card h-100 text-decoration-none shadow-sm">
              <div className="card-body">
                <h2 className="h5 card-title mb-1">{link.title}</h2>
                <p className="card-text text-muted mb-0">{link.description}</p>
              </div>
            </Link>
          </div>
        ))}
      </div>
    </>
  )
}

export default DashboardPage
