import { Navigate } from 'react-router-dom'
import { useAuth } from '../auth/authContext'
import { homePathFor, PATHS } from '../auth/paths'

// "/" -> trang đầu tiên theo vai trò (admin: /admin/dashboard, khách/thợ: /home)
function RoleHomeRedirect() {
  const { user } = useAuth()
  return <Navigate to={user ? homePathFor(user.role) : PATHS.login} replace />
}

export default RoleHomeRedirect
