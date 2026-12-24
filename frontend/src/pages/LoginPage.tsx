import type { SubmitEvent } from 'react'
import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import type { Location } from 'react-router-dom'
import { ApiError, getErrorMessage } from '../api/api'
import { useAuth } from '../auth/authContext'
import AuthLayout from '../components/AuthLayout'
import FormInput from '../components/FormInput'
import PageSpinner from '../components/PageSpinner'
import PasswordInput from '../components/PasswordInput'
import SubmitButton from '../components/SubmitButton'
import { useForm } from '../hooks/useForm'
import { canAccess, homePathFor, PATHS } from '../auth/paths'
import type { LoginForm, Role } from '../types/auth'
import type { FormErrors } from '../types/form'
import { validateLogin } from '../utils/validators'

const initialForm: LoginForm = { phone: '', password: '' }

// ProtectedRoute gửi kèm state.from khi chặn -> đăng nhập xong quay lại trang đó,
// nếu vai trò được vào. Không thì về trang đầu theo vai trò (admin: /admin/dashboard, khách: /home).
function getRedirectPath(state: unknown, role: Role): string {
  const from = (state as { from?: Location } | null)?.from
  if (!from || from.pathname === PATHS.login || !canAccess(role, from.pathname)) {
    return homePathFor(role)
  }
  return from.pathname + from.search + from.hash
}

function LoginPage() {
  const { user, initializing, login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()

  const { values, errors, setErrors, handleChange, validateAll } = useForm(
    initialForm,
    validateLogin,
  )
  const [loading, setLoading] = useState(false)
  const [serverError, setServerError] = useState('')

  async function handleSubmit(e: SubmitEvent<HTMLFormElement>) {
    e.preventDefault()
    setServerError('')
    if (!validateAll()) return

    setLoading(true)
    try {
      const loggedIn = await login({ phone: values.phone.trim(), password: values.password })
      // replace: bấm Back không quay lại form đăng nhập
      navigate(getRedirectPath(location.state, loggedIn.role), { replace: true })
    } catch (err) {
      if (err instanceof ApiError && Object.keys(err.fieldErrors).length > 0) {
        setErrors(err.fieldErrors as FormErrors<LoginForm>)
      } else {
        // 401: "Số điện thoại hoặc mật khẩu không đúng" / "Tài khoản đã bị vô hiệu hoá"
        setServerError(getErrorMessage(err))
      }
      setLoading(false)
    }
  }

  // Đang kiểm tra phiên cũ -> chờ, tránh hiện form rồi lại nhảy đi
  if (initializing) return <PageSpinner />
  // Đã đăng nhập (vd mở lại /login) -> vào thẳng trang của mình.
  // Không áp dụng khi đang submit: lúc đó handleSubmit tự navigate.
  if (user && !loading) {
    return <Navigate to={getRedirectPath(location.state, user.role)} replace />
  }

  return (
    <AuthLayout title="Đăng nhập" subtitle="Chào mừng bạn quay lại">
      {serverError && (
        <div className="alert alert-danger" role="alert">
          {serverError}
        </div>
      )}

      <form noValidate onSubmit={handleSubmit}>
        <FormInput
          name="phone"
          label="Số điện thoại"
          type="tel"
          required
          autoFocus
          autoComplete="username"
          placeholder="0912345678"
          maxLength={10}
          value={values.phone}
          onChange={handleChange}
          error={errors.phone}
        />
        <PasswordInput
          name="password"
          label="Mật khẩu"
          required
          autoComplete="current-password"
          placeholder="Nhập mật khẩu"
          value={values.password}
          onChange={handleChange}
          error={errors.password}
        />

        <div className="mt-4">
          <SubmitButton loading={loading} loadingText="Đang đăng nhập...">
            Đăng nhập
          </SubmitButton>
        </div>
      </form>

      <p className="text-center text-muted mt-4 mb-0">
        Chưa có tài khoản?{' '}
        <Link to="/register" className="fw-semibold text-decoration-none">
          Đăng ký
        </Link>
      </p>
    </AuthLayout>
  )
}

export default LoginPage
