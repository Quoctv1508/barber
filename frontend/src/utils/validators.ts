import type { LoginForm, RegisterForm, UserUpdateForm } from '../types/auth'
import type { BarberForm } from '../types/barber'
import type { FormErrors } from '../types/form'
import type { ServiceForm } from '../types/service'

// ---------------------------------------------------------------------------
// Các luật nhỏ, dùng lại được cho mọi form (login, đổi mật khẩu, hồ sơ...).
// Giữ đúng luật bên backend (UserCreateRequest.java, UserUpdateRequest.java, LoginRequest.java,
// BarberCreateRequest.java, BarberUpdateRequest.java).
// ---------------------------------------------------------------------------
export const PHONE_REGEX = /^0\d{9}$/
export const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
export const URL_REGEX = /^https?:\/\/.+/

export const FULLNAME_MAX = 100
export const EMAIL_MAX = 150
export const AVATAR_URL_MAX = 500
export const PASSWORD_MIN = 6
export const PASSWORD_MAX = 72
export const BIO_MAX = 1000
export const EXPERIENCE_MIN = 0
export const EXPERIENCE_MAX = 60
// Dịch vụ (ServiceRequest.java)
export const SERVICE_NAME_MAX = 150
export const SERVICE_DESCRIPTION_MAX = 1000
export const SERVICE_IMAGE_URL_MAX = 500
export const PRICE_MAX_DIGITS = 12 // DECIMAL(12,0)
export const DURATION_MIN = 1
export const DURATION_MAX = 480

export const isBlank = (value: string) => value.trim() === ''
export const isPhone = (value: string) => PHONE_REGEX.test(value)
export const isEmail = (value: string) => EMAIL_REGEX.test(value)
export const isUrl = (value: string) => URL_REGEX.test(value)
export const isLengthBetween = (value: string, min: number, max: number) =>
  value.length >= min && value.length <= max

// ---------------------------------------------------------------------------
// Validate cho từng form = ghép các luật nhỏ ở trên.
// Trả về object lỗi; {} rỗng nghĩa là hợp lệ.
// Sau này thêm validateLogin(form: LoginForm) ngay bên dưới.
// ---------------------------------------------------------------------------
export function validateRegister(form: RegisterForm): FormErrors<RegisterForm> {
  const errors: FormErrors<RegisterForm> = {}

  if (isBlank(form.fullName)) {
    errors.fullName = 'Họ tên không được để trống'
  } else if (form.fullName.length > FULLNAME_MAX) {
    errors.fullName = `Họ tên tối đa ${FULLNAME_MAX} ký tự`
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

// Đăng nhập: backend chỉ yêu cầu không trống (LoginRequest.java).
// Kiểm tra thêm định dạng số điện thoại để báo lỗi ngay, khỏi gọi server.
// Không kiểm tra độ dài mật khẩu: sai thì server trả 401.
export function validateLogin(form: LoginForm): FormErrors<LoginForm> {
  const errors: FormErrors<LoginForm> = {}

  const phone = form.phone.trim()
  if (phone === '') {
    errors.phone = 'Vui lòng nhập số điện thoại'
  } else if (!isPhone(phone)) {
    errors.phone = 'Số điện thoại phải gồm 10 số, bắt đầu bằng 0'
  }

  if (form.password === '') {
    errors.password = 'Vui lòng nhập mật khẩu'
  }

  return errors
}

// Khớp luật của UserUpdateRequest.java. Email và avatar không bắt buộc.
export function validateUserUpdate(form: UserUpdateForm): FormErrors<UserUpdateForm> {
  const errors: FormErrors<UserUpdateForm> = {}

  const fullName = form.fullName.trim()
  if (fullName === '') {
    errors.fullName = 'Họ tên không được để trống'
  } else if (fullName.length > FULLNAME_MAX) {
    errors.fullName = `Họ tên tối đa ${FULLNAME_MAX} ký tự`
  }

  const email = form.email.trim()
  if (email !== '') {
    if (!isEmail(email)) errors.email = 'Email không hợp lệ'
    else if (email.length > EMAIL_MAX) errors.email = `Email tối đa ${EMAIL_MAX} ký tự`
  }

  const avatarUrl = form.avatarUrl.trim()
  if (avatarUrl !== '') {
    if (!isUrl(avatarUrl)) errors.avatarUrl = 'Link ảnh đại diện không hợp lệ'
    else if (avatarUrl.length > AVATAR_URL_MAX) {
      errors.avatarUrl = `Link ảnh tối đa ${AVATAR_URL_MAX} ký tự`
    }
  }

  return errors
}

// Luật chung của form thợ khi tạo và khi sửa (BarberCreateRequest.java, BarberUpdateRequest.java).
// Họ tên / email / avatar giống hệt UserUpdateRequest -> dùng lại validateUserUpdate.
function validateBarberCommon(form: BarberForm): FormErrors<BarberForm> {
  const errors: FormErrors<BarberForm> = { ...validateUserUpdate(form) }

  if (form.bio.trim().length > BIO_MAX) {
    errors.bio = `Giới thiệu tối đa ${BIO_MAX} ký tự`
  }

  const years = form.experienceYears.trim()
  if (years === '') {
    errors.experienceYears = 'Số năm kinh nghiệm không được để trống'
  } else if (!/^\d+$/.test(years) || Number(years) < EXPERIENCE_MIN || Number(years) > EXPERIENCE_MAX) {
    errors.experienceYears = `Số năm kinh nghiệm phải từ ${EXPERIENCE_MIN} đến ${EXPERIENCE_MAX}`
  }

  return errors
}

// Tạo thợ: thêm số điện thoại và mật khẩu (bắt buộc)
export function validateBarberCreate(form: BarberForm): FormErrors<BarberForm> {
  const errors = validateBarberCommon(form)

  if (!isPhone(form.phone.trim())) {
    errors.phone = 'Số điện thoại phải gồm 10 số, bắt đầu bằng 0'
  }

  if (!isLengthBetween(form.password, PASSWORD_MIN, PASSWORD_MAX)) {
    errors.password = `Mật khẩu phải từ ${PASSWORD_MIN}-${PASSWORD_MAX} ký tự`
  }

  return errors
}

// Sửa thợ: không đổi số điện thoại, mật khẩu -> bỏ qua 2 ô này
export function validateBarberUpdate(form: BarberForm): FormErrors<BarberForm> {
  return validateBarberCommon(form)
}

// Thêm / sửa dịch vụ: khớp luật của ServiceRequest.java.
// Giá chỉ nhận chữ số (không dấu chấm/phẩy) để không đoán sai "100.000" là 100 nghìn hay 100.
export function validateService(form: ServiceForm): FormErrors<ServiceForm> {
  const errors: FormErrors<ServiceForm> = {}

  const name = form.name.trim()
  if (name === '') {
    errors.name = 'Tên dịch vụ không được để trống'
  } else if (name.length > SERVICE_NAME_MAX) {
    errors.name = `Tên dịch vụ tối đa ${SERVICE_NAME_MAX} ký tự`
  }

  if (form.description.trim().length > SERVICE_DESCRIPTION_MAX) {
    errors.description = `Mô tả tối đa ${SERVICE_DESCRIPTION_MAX} ký tự`
  }

  const price = form.price.trim()
  if (price === '') {
    errors.price = 'Giá không được để trống'
  } else if (!/^\d+$/.test(price)) {
    errors.price = 'Giá phải là số nguyên không âm, chỉ gồm chữ số (vd 100000)'
  } else if (price.replace(/^0+(?=\d)/, '').length > PRICE_MAX_DIGITS) {
    errors.price = `Giá tối đa ${PRICE_MAX_DIGITS} chữ số`
  }

  const duration = form.durationMinutes.trim()
  if (duration === '') {
    errors.durationMinutes = 'Thời lượng không được để trống'
  } else if (!/^\d+$/.test(duration) || Number(duration) < DURATION_MIN || Number(duration) > DURATION_MAX) {
    errors.durationMinutes = `Thời lượng phải từ ${DURATION_MIN} đến ${DURATION_MAX} phút`
  }

  const imageUrl = form.imageUrl.trim()
  if (imageUrl !== '') {
    if (!isUrl(imageUrl)) errors.imageUrl = 'Link ảnh không hợp lệ'
    else if (imageUrl.length > SERVICE_IMAGE_URL_MAX) {
      errors.imageUrl = `Link ảnh tối đa ${SERVICE_IMAGE_URL_MAX} ký tự`
    }
  }

  return errors
}
