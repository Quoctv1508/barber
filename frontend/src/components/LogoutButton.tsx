import { useCallback, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/authContext'
import { PATHS } from '../auth/paths'
import ConfirmDialog from './ConfirmDialog'

type LogoutButtonProps = { className?: string }

// Nút "Đăng xuất" kèm bảng xác nhận. Dùng chung cho menu admin, trang khách, trang 403.
function LogoutButton({ className = 'btn btn-outline-secondary' }: LogoutButtonProps) {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [confirmOpen, setConfirmOpen] = useState(false)
  const [loggingOut, setLoggingOut] = useState(false)

  // useCallback: giữ nguyên hàm giữa các lần render để ConfirmDialog không gắn lại sự kiện phím Esc
  const closeConfirm = useCallback(() => setConfirmOpen(false), [])

  async function handleLogout() {
    setLoggingOut(true)
    try {
      await logout()
    } finally {
      navigate(PATHS.login, { replace: true })
    }
  }

  return (
    <>
      <button type="button" className={className} onClick={() => setConfirmOpen(true)}>
        Đăng xuất
      </button>
      <ConfirmDialog
        show={confirmOpen}
        title="Đăng xuất"
        confirmText={loggingOut ? 'Đang đăng xuất...' : 'Đăng xuất'}
        cancelText="Ở lại"
        loading={loggingOut}
        onConfirm={handleLogout}
        onCancel={closeConfirm}
      >
        Bạn có chắc muốn đăng xuất khỏi tài khoản <strong>{user?.fullName}</strong> không?
      </ConfirmDialog>
    </>
  )
}

export default LogoutButton
