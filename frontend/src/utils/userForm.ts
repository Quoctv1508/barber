import type { Role, UserResponse, UserUpdateForm, UserUpdateRequest } from '../types/auth'

// Dùng chung cho form sửa user của admin (UserEditPage) và trang hồ sơ của chính mình (ProfilePage).

export const ROLE_LABEL: Record<Role, string> = {
  CUSTOMER: 'Khách hàng',
  BARBER: 'Thợ cắt tóc',
  ADMIN: 'Quản trị viên',
}

// UserResponse (null) -> giá trị ban đầu của form ('')
export function userToForm(user: UserResponse): UserUpdateForm {
  return {
    fullName: user.fullName,
    email: user.email ?? '',
    avatarUrl: user.avatarUrl ?? '',
  }
}

// Form -> body gửi server. Ô trống -> null để server xoá giá trị cũ.
export function userFormToRequest(form: UserUpdateForm): UserUpdateRequest {
  return {
    fullName: form.fullName.trim(),
    email: form.email.trim() || null,
    avatarUrl: form.avatarUrl.trim() || null,
  }
}
