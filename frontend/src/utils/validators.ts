import type { RegisterForm } from '../types/auth'
import type { FormErrors } from '../types/form'

// ---------------------------------------------------------------------------
// Các luật nhỏ, dùng lại được cho mọi form (login, đổi mật khẩu, hồ sơ...).
// Giữ đúng luật bên backend (RegisterRequest.java).
// ---------------------------------------------------------------------------
export const PHONE_REGEX = /^0\d{9}$/
export const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

export const FULLNAME_MAX = 100
export const PASSWORD_MIN = 6
export const PASSWORD_MAX = 72

export const isBlank = (value: string) => value.trim() === ''
export const isPhone = (value: string) => PHONE_REGEX.test(value)
export const isEmail = (value: string) => EMAIL_REGEX.test(value)
export const isLengthBetween = (value: string, min: number, max: number) =>
  value.length >= min && value.length <= max

// ---------------------------------------------------------------------------
// Validate cho từng form = ghép các luật nhỏ ở trên.
// Trả về object lỗi; {} rỗng nghĩa là hợp lệ.
// Sau này thêm validateLogin(form: LoginForm) ngay bên dưới.
// ---------------------------------------------------------------------------
export function validateRegister(form: RegisterForm): FormErrors<RegisterForm> {
  const errors: FormErrors<RegisterForm> = {}

  if (isBlank(form.fullname)) {
    errors.fullname = 'Họ tên không được để trống'
  } else if (form.fullname.length > FULLNAME_MAX) {
    errors.fullname = `Họ tên tối đa ${FULLNAME_MAX} ký tự`
  }

  if (!isPhone(form.phone)) {
    errors.phone = 'Số điện thoại phải gồm 10 số, bắt đầu bằng 0'
  }

  // Email không bắt buộc: chỉ kiểm tra khi có nhập
  if (!isBlank(form.email) && !isEmail(form.email.trim())) {
    errors.email = 'Email không hợp lệ'
  }

  if (!isLengthBetween(form.password, PASSWORD_MIN, PASSWORD_MAX)) {
    errors.password = `Mật khẩu phải từ ${PASSWORD_MIN}-${PASSWORD_MAX} ký tự`
  }

  if (form.confirmPassword !== form.password) {
    errors.confirmPassword = 'Mật khẩu nhập lại không khớp'
  }

  return errors
}
