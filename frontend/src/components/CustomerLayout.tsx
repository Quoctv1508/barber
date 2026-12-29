import { useState } from 'react'
import { Link, NavLink, Outlet } from 'react-router-dom'
import '../assets/css/CustomerLayout.css'
import { useAuth } from '../auth/authContext'
import { PATHS } from '../auth/paths'
import LogoutButton from './LogoutButton'

// ---------------------------------------------------------------------------
// Khung trang cho khách / thợ: thanh menu ngang trên cùng + nội dung.
// Màn hình nhỏ: menu thu vào nút ☰. Mở/đóng bằng state React (không dùng bootstrap.js),
// class "collapse show" của Bootstrap CSS lo phần ẩn/hiện.
// ---------------------------------------------------------------------------
function CustomerLayout() {
  const { user } = useAuth()
  const [menuOpen, setMenuOpen] = useState(false)
  const closeMenu = () => setMenuOpen(false)

  const navClass = ({ isActive }: { isActive: boolean }) => `nav-link${isActive ? ' active' : ''}`

  return (
    <div className="customer-shell">
      <nav className="navbar navbar-expand-md navbar-dark bg-dark sticky-top" aria-label="Menu chính">
        <div className="container">
          <Link to={PATHS.home} className="navbar-brand fw-bold" onClick={closeMenu}>
            ✂ Barber
          </Link>

          <button
            type="button"
            className="navbar-toggler"
            onClick={() => setMenuOpen((open) => !open)}
            aria-controls="customer-nav"
            aria-expanded={menuOpen}
            aria-label={menuOpen ? 'Ẩn menu' : 'Hiện menu'}
          >
            <span className="navbar-toggler-icon" />
          </button>

          <div id="customer-nav" className={`collapse navbar-collapse${menuOpen ? ' show' : ''}`}>
            <ul className="navbar-nav me-auto">
              <li className="nav-item">
                <NavLink to={PATHS.home} className={navClass} onClick={closeMenu}>
                  Dịch vụ
                </NavLink>
              </li>
              <li className="nav-item">
                <NavLink to={PATHS.profile} className={navClass} onClick={closeMenu}>
                  Hồ sơ
                </NavLink>
              </li>
              {user?.role === 'ADMIN' && (
                <li className="nav-item">
                  <NavLink to={PATHS.adminDashboard} className={navClass} onClick={closeMenu}>
                    Trang quản trị
                  </NavLink>
                </li>
              )}
            </ul>

            {user && (
              <div className="d-flex align-items-center gap-2 py-2 py-md-0">
                {user.avatarUrl ? (
                  <img src={user.avatarUrl} alt="" className="customer-avatar" />
                ) : (
                  <span className="customer-avatar" aria-hidden="true">
                    {user.fullName.trim().charAt(0).toUpperCase()}
                  </span>
                )}
                <span className="text-white text-truncate customer-name">{user.fullName}</span>
                <LogoutButton className="btn btn-outline-light btn-sm ms-2" />
              </div>
            )}
          </div>
        </div>
      </nav>

      <main className="container py-4">
        <Outlet />
      </main>
    </div>
  )
}

export default CustomerLayout
