import { createBrowserRouter, Link, Navigate } from 'react-router-dom'
import { PATHS } from './auth/paths'
import CustomerLayout from './components/CustomerLayout'
import MainLayout from './components/MainLayout'
import ProtectedRoute from './components/ProtectedRoute'
import RoleHomeRedirect from './components/RoleHomeRedirect'
import RoleRoute from './components/RoleRoute'
import BarberFormPage from './pages/BarberFormPage'
import BarberSchedulePage from './pages/BarberSchedulePage'
import BarbersPage from './pages/BarbersPage'
import DashboardPage from './pages/DashboardPage'
import HomePage from './pages/HomePage'
import LoginPage from './pages/LoginPage'
import ProfilePage from './pages/ProfilePage'
import RegisterPage from './pages/RegisterPage'
import ServiceFormPage from './pages/ServiceFormPage'
import ServicesPage from './pages/ServicesPage'
import UserEditPage from './pages/UserEditPage'
import UsersPage from './pages/UsersPage'

// Khai báo đường dẫn -> trang. Thêm trang mới: thêm 1 object vào đây.
export const router = createBrowserRouter([
  // Trang đăng nhập / đăng ký có giao diện riêng (card giữa màn hình), không có menu
  { path: PATHS.login, element: <LoginPage /> },
  { path: PATHS.register, element: <RegisterPage /> },

  // Các trang phải đăng nhập
  {
    element: <ProtectedRoute />,
    children: [
      { path: '/', element: <RoleHomeRedirect /> },
      // Khách / thợ (admin cũng xem được), dùng CustomerLayout (menu ngang trên cùng)
      {
        element: <CustomerLayout />,
        children: [
          { path: PATHS.home, element: <HomePage /> },
          { path: PATHS.profile, element: <ProfilePage /> },
        ],
      },

      // Khu quản trị: chỉ ADMIN, dùng MainLayout (menu bên trái)
      {
        element: <RoleRoute allow={['ADMIN']} />,
        children: [
          {
            element: <MainLayout />,
            children: [
              { path: '/admin', element: <Navigate to={PATHS.adminDashboard} replace /> },
              { path: PATHS.adminDashboard, element: <DashboardPage /> },
              { path: PATHS.adminUsers, element: <UsersPage /> },
              { path: '/admin/users/:id/edit', element: <UserEditPage /> },
              { path: PATHS.adminBarbers, element: <BarbersPage /> },
              { path: PATHS.adminBarberNew, element: <BarberFormPage /> },
              { path: '/admin/barbers/:id/edit', element: <BarberFormPage /> },
              { path: '/admin/barbers/:id/schedule', element: <BarberSchedulePage /> },
              { path: PATHS.adminServices, element: <ServicesPage /> },
              { path: PATHS.adminServiceNew, element: <ServiceFormPage /> },
              { path: '/admin/services/:id/edit', element: <ServiceFormPage /> },
            ],
          },
        ],
      },
    ],
  },

  {
    path: '*',
    element: (
      <div className="container py-5 text-center">
        <h1 className="h3">404 - Không tìm thấy trang</h1>
        <Link to="/">Về trang chủ</Link>
      </div>
    ),
  },
])
