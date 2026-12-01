import { NavLink, Outlet } from 'react-router-dom'

// Khung chung cho các trang bên trong app: thanh menu trên cùng + nội dung.
// <Outlet /> là chỗ react-router "đổ" trang con vào (UsersPage, sau này BookingsPage...)
function MainLayout() {
  // NavLink tự thêm class "active" khi đang ở đúng trang
  const linkClass = ({ isActive }: { isActive: boolean }) =>
    `nav-link ${isActive ? 'active fw-semibold' : ''}`

  return (
    <>
      <nav className="navbar navbar-expand bg-dark" data-bs-theme="dark">
        <div className="container">
          <NavLink to="/" className="navbar-brand fw-bold">
            ✂ Barber
          </NavLink>
          <div className="navbar-nav">
            <NavLink to="/users" className={linkClass}>
              Người dùng
            </NavLink>
            <NavLink to="/register" className={linkClass}>
              Đăng ký
            </NavLink>
          </div>
        </div>
      </nav>

      <main className="container py-4">
        <Outlet />
      </main>
    </>
  )
}

export default MainLayout
