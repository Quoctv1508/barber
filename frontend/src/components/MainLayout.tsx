import type { ReactNode } from 'react'
import { useEffect, useState } from 'react'
import { NavLink, Outlet } from 'react-router-dom'
import '../assets/css/MainLayout.css'
import { useAuth } from '../auth/authContext'
import { PATHS } from '../auth/paths'
import type { Role } from '../types/auth'
import LogoutButton from './LogoutButton'

const ROLE_LABEL: Record<Role, string> = {
  CUSTOMER: 'Khách hàng',
  BARBER: 'Thợ cắt tóc',
  ADMIN: 'Quản trị viên',
}

// Khớp breakpoint lg của Bootstrap và media query trong MainLayout.css
const DESKTOP_QUERY = '(min-width: 992px)'
const COLLAPSED_KEY = 'sidebarCollapsed' // nhớ trạng thái thu gọn trên máy tính sau F5

const isDesktop = () => window.matchMedia(DESKTOP_QUERY).matches

// Icon SVG nhỏ cho menu (không cần thêm thư viện icon)
function Icon({ children }: { children: ReactNode }) {
  return (
    <svg
      width="20"
      height="20"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      {children}
    </svg>
  )
}

type MenuItem = { to: string; label: string; icon: ReactNode; end?: boolean }

// ---------------------------------------------------------------------------
// Khung chung cho các trang bên trong app: menu dọc bên trái + thanh trên + nội dung.
// <Outlet /> là chỗ react-router "đổ" trang con vào (DashboardPage, UsersPage...)
// ---------------------------------------------------------------------------
function MainLayout() {
  const { user } = useAuth()

  // Máy tính: mặc định mở, người dùng thu gọn được. Điện thoại: mặc định đóng.
  const [desktopOpen, setDesktopOpen] = useState(() => localStorage.getItem(COLLAPSED_KEY) !== '1')
  const [mobileOpen, setMobileOpen] = useState(false)
  const [desktop, setDesktop] = useState(isDesktop)

  // Theo dõi đổi kích thước màn hình (xoay điện thoại, kéo cửa sổ)
  useEffect(() => {
    const mq = window.matchMedia(DESKTOP_QUERY)
    const onChange = (e: MediaQueryListEvent) => {
      setDesktop(e.matches)
      if (e.matches) setMobileOpen(false)
    }
    mq.addEventListener('change', onChange)
    return () => mq.removeEventListener('change', onChange)
  }, [])

  // Esc đóng menu trượt trên điện thoại
  useEffect(() => {
    if (!mobileOpen) return
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setMobileOpen(false)
    }
    document.addEventListener('keydown', onKey)
    return () => document.removeEventListener('keydown', onKey)
  }, [mobileOpen])

  const sidebarOpen = desktop ? desktopOpen : mobileOpen

  function toggleSidebar() {
    if (desktop) {
      setDesktopOpen((open) => {
        localStorage.setItem(COLLAPSED_KEY, open ? '1' : '0')
        return !open
      })
    } else {
      setMobileOpen((open) => !open)
    }
  }

  // Trên điện thoại: chọn 1 mục thì tự đóng menu
  const closeMobile = () => setMobileOpen(false)

  const menu: MenuItem[] = [
    {
      to: PATHS.adminDashboard,
      label: 'Tổng quan',
      icon: (
        <Icon>
          <rect x="3" y="3" width="7" height="9" rx="1" />
          <rect x="14" y="3" width="7" height="5" rx="1" />
          <rect x="14" y="12" width="7" height="9" rx="1" />
          <rect x="3" y="16" width="7" height="5" rx="1" />
        </Icon>
      ),
    },
    {
      to: PATHS.adminUsers,
      label: 'Người dùng',
      end: true, // không sáng mục này khi đang ở /admin/users/:id/edit
      icon: (
        <Icon>
          <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2" />
          <circle cx="9" cy="7" r="4" />
          <path d="M23 21v-2a4 4 0 0 0-3-3.87" />
          <path d="M16 3.13a4 4 0 0 1 0 7.75" />
        </Icon>
      ),
    },
    {
      to: PATHS.adminBarbers,
      label: 'Thợ cắt tóc',
      icon: (
        <Icon>
          <circle cx="6" cy="6" r="3" />
          <circle cx="6" cy="18" r="3" />
          <line x1="20" y1="4" x2="8.12" y2="15.88" />
          <line x1="14.47" y1="14.48" x2="20" y2="20" />
          <line x1="8.12" y1="8.12" x2="12" y2="12" />
        </Icon>
      ),
    },
    {
      to: PATHS.adminServices,
      label: 'Dịch vụ',
      icon: (
        <Icon>
          <path d="M20.59 13.41l-7.17 7.17a2 2 0 0 1-2.83 0L2 12V2h10l8.59 8.59a2 2 0 0 1 0 2.82z" />
          <line x1="7" y1="7" x2="7.01" y2="7" />
        </Icon>
      ),
    },
  ]

  const accountMenu: MenuItem[] = user
    ? [
        {
          to: PATHS.adminUserEdit(user.id),
          label: 'Hồ sơ của tôi',
          icon: (
            <Icon>
              <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2" />
              <circle cx="12" cy="7" r="4" />
            </Icon>
          ),
        },
      ]
    : []

  const renderLink = (item: MenuItem) => (
    <NavLink
      key={item.to}
      to={item.to}
      end={item.end}
      className="app-sidebar__link"
      onClick={closeMobile}
    >
      {item.icon}
      <span>{item.label}</span>
    </NavLink>
  )

  return (
    <>
      <aside
        id="app-sidebar"
        className={`app-sidebar ${sidebarOpen ? 'is-open' : ''}`}
        aria-label="Menu chính"
        // Khi menu đang thu vào: không cho Tab vào các link bị ẩn
        inert={!sidebarOpen}
      >
        <NavLink to={PATHS.adminDashboard} className="app-sidebar__brand" onClick={closeMobile}>
          ✂ Barber
        </NavLink>

        <nav className="app-sidebar__nav">
          <div className="app-sidebar__section">Quản lý</div>
          {menu.map(renderLink)}
          <div className="app-sidebar__section mt-2">Tài khoản</div>
          {accountMenu.map(renderLink)}
        </nav>

        {user && (
          <div className="app-sidebar__footer">
            <div className="d-flex align-items-center gap-2 mb-3">
              {user.avatarUrl ? (
                <img src={user.avatarUrl} alt="" className="app-avatar" />
              ) : (
                <span className="app-avatar" aria-hidden="true">
                  {user.fullName.trim().charAt(0).toUpperCase()}
                </span>
              )}
              <div className="text-truncate">
                <div className="fw-semibold text-white text-truncate">{user.fullName}</div>
                <div className="small text-secondary">{ROLE_LABEL[user.role]}</div>
              </div>
            </div>
            {/* Nút + bảng xác nhận đăng xuất dùng chung (LogoutButton) */}
            <LogoutButton className="btn btn-outline-light btn-sm w-100" />
          </div>
        )}
      </aside>

      {/* Nền tối phía sau menu trên điện thoại: bấm vào để đóng */}
      {!desktop && mobileOpen && <div className="app-sidebar-backdrop" onClick={closeMobile} />}

      <div className={`app-main ${desktop && desktopOpen ? 'has-sidebar' : ''}`}>
        <header className="app-topbar">
          <button
            type="button"
            className="app-topbar__toggle"
            onClick={toggleSidebar}
            aria-controls="app-sidebar"
            aria-expanded={sidebarOpen}
            aria-label={sidebarOpen ? 'Ẩn menu' : 'Hiện menu'}
            title={sidebarOpen ? 'Ẩn menu' : 'Hiện menu'}
          >
            <Icon>
              <line x1="3" y1="6" x2="21" y2="6" />
              <line x1="3" y1="12" x2="21" y2="12" />
              <line x1="3" y1="18" x2="21" y2="18" />
            </Icon>
          </button>
          {/* Menu đang thu vào thì hiện tên app trên thanh trên */}
          {!sidebarOpen && <span className="fw-bold">✂ Barber</span>}
        </header>

        <main className="container-fluid px-3 px-lg-4 py-4">
          <Outlet />
        </main>
      </div>

    </>
  )
}

export default MainLayout
