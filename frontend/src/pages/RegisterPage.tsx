import type { SubmitEvent } from 'react'
import { useState } from 'react'
import { ApiError, getErrorMessage } from '../api/api'
import { registerUser } from '../api/authApi'
import AuthLayout from '../components/AuthLayout'
import FormInput from '../components/FormInput'
import PasswordInput from '../components/PasswordInput'
import SubmitButton from '../components/SubmitButton'
import { useForm } from '../hooks/useForm'
import type { RegisterForm, UserCreateRequest } from '../types/auth'
import type { FormErrors } from '../types/form'
import { FULLNAME_MAX, validateRegister } from '../utils/validators'

const initialForm: RegisterForm = {
  fullName: '',
  phone: '',
  email: '',
  password: '',
  confirmPassword: '',
}

// Form -> body gửi server (bỏ confirmPassword; email rỗng -> undefined để không gửi)
function toRequest(form: RegisterForm): UserCreateRequest {
  return {
    fullName: form.fullName.trim(),
    phone: form.phone,
    email: form.email.trim() || undefined,
    password: form.password,
  }
}

function RegisterPage() {
  // State form + onChange + validate nằm trong hook dùng chung
  const { values, errors, setErrors, handleChange, validateAll, reset } = useForm(
    initialForm,
    validateRegister,
  )
  // State riêng của trang: trạng thái gửi request
  const [loading, setLoading] = useState(false)
  const [serverError, setServerError] = useState('')
  const [success, setSuccess] = useState(false)

  async function handleSubmit(e: SubmitEvent<HTMLFormElement>) {
    e.preventDefault()
    setServerError('')
    setSuccess(false)
    if (!validateAll()) return

    setLoading(true)
    try {
      await registerUser(toRequest(values))
      setSuccess(true)
      reset()
    } catch (err) {
      // Backend trả lỗi theo từng ô (vd "Số điện thoại đã tồn tại") -> hiện ngay dưới ô đó
      if (err instanceof ApiError && Object.keys(err.fieldErrors).length > 0) {
        setErrors(err.fieldErrors as FormErrors<RegisterForm>)
      } else {
        setServerError(getErrorMessage(err))
      }
    } finally {
      setLoading(false)
    }
  }

  return (
    <AuthLayout title="Tạo tài khoản" subtitle="Đăng ký để đặt lịch cắt tóc nhanh hơn">
      {serverError && <div className="alert alert-danger">{serverError}</div>}
      {success && (
        <div className="alert alert-success">Đăng ký thành công! Bạn có thể đăng nhập ngay.</div>
      )}

      <form noValidate onSubmit={handleSubmit}>
        <FormInput
          name="fullName"
          label="Họ tên"
          required
          placeholder="Nguyễn Văn A"
          maxLength={FULLNAME_MAX}
          value={values.fullName}
          onChange={handleChange}
          error={errors.fullName}
        />
        <FormInput
          name="phone"
          label="Số điện thoại"
          type="tel"
          required
          placeholder="0912345678"
          maxLength={10}
          value={values.phone}
          onChange={handleChange}
          error={errors.phone}
        />
        <FormInput
          name="email"
          label="Email"
          type="email"
          hint="(không bắt buộc)"
          placeholder="ban@example.com"
          value={values.email}
          onChange={handleChange}
          error={errors.email}
        />
        <PasswordInput
          name="password"
          label="Mật khẩu"
          required
          placeholder="Tối thiểu 8 ký tự"
          autoComplete="new-password"
          value={values.password}
          onChange={handleChange}
          error={errors.password}
        />
        <PasswordInput
          name="confirmPassword"
          label="Nhập lại mật khẩu"
          required
          placeholder="Nhập lại mật khẩu"
          autoComplete="new-password"
          value={values.confirmPassword}
          onChange={handleChange}
          error={errors.confirmPassword}
        />

        <div className="mt-4">
          <SubmitButton loading={loading}>Đăng ký</SubmitButton>
        </div>
      </form>

      <p className="text-center text-muted mt-4 mb-0">
        Đã có tài khoản?{' '}
        {/* Khi thêm react-router: đổi thành <Link to="/login"> */}
        <a href="#" className="fw-semibold text-decoration-none">
          Đăng nhập
        </a>
      </p>
    </AuthLayout>
  )
}

export default RegisterPage
