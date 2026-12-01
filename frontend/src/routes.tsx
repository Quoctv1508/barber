import { createBrowserRouter, Link, Navigate } from 'react-router-dom'
import MainLayout from './components/MainLayout'
import RegisterPage from './pages/RegisterPage'
import UsersPage from './pages/UsersPage'

// Khai báo đường dẫn -> trang. Thêm trang mới: thêm 1 object vào đây.
export const router = createBrowserRouter([
  // Trang đăng ký có giao diện riêng (card giữa màn hình), không có menu
  { path: '/register', element: <RegisterPage /> },

  // Các trang bên trong app dùng chung MainLayout (có menu)
  {
    element: <MainLayout />,
    children: [
      { path: '/', element: <Navigate to="/users" replace /> },
      { path: '/users', element: <UsersPage /> },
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
