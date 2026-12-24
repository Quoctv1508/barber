import type { SubmitEvent } from 'react'
import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { PATHS } from '../auth/paths'
import { ApiError, getErrorMessage } from '../api/api'
import { getUserById, updateUser } from '../api/userApi'
import FormInput from '../components/FormInput'
import SubmitButton from '../components/SubmitButton'
import { useForm } from '../hooks/useForm'
import type { UserResponse, UserUpdateForm, UserUpdateRequest } from '../types/auth'
import type { FormErrors } from '../types/form'
import {
  AVATAR_URL_MAX,
  EMAIL_MAX,
  FULLNAME_MAX,
  isUrl,
  validateUserUpdate,
} from '../utils/validators'

// UserResponse (null) -> giá trị ban đầu của form ('')
function toForm(user: UserResponse): UserUpdateForm {
  return {
    fullName: user.fullName,
    email: user.email ?? '',
    avatarUrl: user.avatarUrl ?? '',
  }
}

// Form -> body gửi server. Ô trống -> null để server xoá giá trị cũ.
function toRequest(form: UserUpdateForm): UserUpdateRequest {
  return {
    fullName: form.fullName.trim(),
    email: form.email.trim() || null,
    avatarUrl: form.avatarUrl.trim() || null,
  }
}

// ---------------------------------------------------------------------------
// Trang: lấy id trên URL, tải user, xong mới dựng form.
// Dựng form SAU khi có dữ liệu -> useForm nhận đúng giá trị ban đầu,
// không cần thêm setValues vào hook.
// ---------------------------------------------------------------------------
function UserEditPage() {
  const { id } = useParams()
  const userId = Number(id)
  const validId = Number.isInteger(userId) && userId > 0

  const [user, setUser] = useState<UserResponse | null>(null)
  // Lưu kèm id để lỗi của user cũ không hiện khi chuyển sang user khác
  const [loadError, setLoadError] = useState<{ id: number; message: string } | null>(null)

  useEffect(() => {
    if (!validId) return
    let ignore = false

    getUserById(userId)
      .then((res) => { if (!ignore) setUser(res) })
      .catch((err) => {
        if (!ignore) setLoadError({ id: userId, message: getErrorMessage(err) })
      })

    return () => { ignore = true }
  }, [userId, validId])

  // Suy ra từ state thay vì setLoading trong effect
  const error = !validId
    ? 'Mã người dùng không hợp lệ'
    : loadError?.id === userId ? loadError.message : ''
  const loading = !error && user?.id !== userId

  return (
    <>
      <div className="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-4">
        <div>
          <h1 className="h3 fw-bold mb-0">Sửa người dùng</h1>
          <p className="text-muted mb-0">Cập nhật họ tên, email và ảnh đại diện</p>
        </div>
        <Link to={PATHS.adminUsers} className="btn btn-outline-dark">
          ← Quay lại danh sách
        </Link>
      </div>

      {loading && (
        <div className="text-center py-5">
          <span className="spinner-border" aria-hidden="true" />
        </div>
      )}

      {!loading && error && <div className="alert alert-danger">{error}</div>}

      {!loading && !error && user && (
        // key: đổi sang user khác -> React dựng lại form với dữ liệu mới
        <UserEditForm key={user.id} user={user} onSaved={setUser} />
      )}
    </>
  )
}

// ---------------------------------------------------------------------------
// Form sửa user
// ---------------------------------------------------------------------------
type UserEditFormProps = {
  user: UserResponse
  onSaved: (user: UserResponse) => void
}

function UserEditForm({ user, onSaved }: UserEditFormProps) {
  const { values, errors, setErrors, handleChange, validateAll } = useForm(
    toForm(user),
    validateUserUpdate,
  )
  const [saving, setSaving] = useState(false)
  const [serverError, setServerError] = useState('')
  const [success, setSuccess] = useState(false)

  async function handleSubmit(e: SubmitEvent<HTMLFormElement>) {
    e.preventDefault()
    setServerError('')
    setSuccess(false)
    if (!validateAll()) return

    setSaving(true)
    try {
      const updated = await updateUser(user.id, toRequest(values))
      onSaved(updated)
      setSuccess(true)
    } catch (err) {
      // 400 (sai dữ liệu) / 409 (email trùng) -> hiện lỗi dưới đúng ô
      if (err instanceof ApiError && Object.keys(err.fieldErrors).length > 0) {
        setErrors(err.fieldErrors as FormErrors<UserUpdateForm>)
      } else {
        setServerError(getErrorMessage(err))
      }
    } finally {
      setSaving(false)
    }
  }

  const avatarPreview = values.avatarUrl.trim()

  return (
    <div className="card shadow-sm border-0">
      <div className="card-body p-4">
        {serverError && <div className="alert alert-danger">{serverError}</div>}
        {success && <div className="alert alert-success">Cập nhật thành công!</div>}

        <div className="row g-4">
          {/* Cột trái: ảnh + thông tin không sửa được */}
          <div className="col-md-4 text-center">
            {avatarPreview && isUrl(avatarPreview) ? (
              <img
                src={avatarPreview}
                alt="Ảnh đại diện"
                className="rounded-circle border mb-3"
                style={{ width: 120, height: 120, objectFit: 'cover' }}
              />
            ) : (
              <div
                className="rounded-circle bg-secondary-subtle text-secondary d-inline-flex align-items-center justify-content-center fw-bold fs-1 mb-3"
                style={{ width: 120, height: 120 }}
              >
                {user.fullName.trim().charAt(0).toUpperCase() || '?'}
              </div>
            )}
            <div className="fw-semibold">{user.fullName}</div>
            <div className="text-muted small mb-2">#{user.id}</div>
            <span className="badge rounded-pill text-bg-secondary">{user.role}</span>
          </div>

          {/* Cột phải: form */}
          <div className="col-md-8">
            <form noValidate onSubmit={handleSubmit}>
              <FormInput
                name="phone"
                label="Số điện thoại"
                hint="(không thể thay đổi)"
                value={user.phone}
                disabled
                readOnly
              />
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
                name="email"
                label="Email"
                type="email"
                hint="(không bắt buộc)"
                placeholder="ban@example.com"
                maxLength={EMAIL_MAX}
                value={values.email}
                onChange={handleChange}
                error={errors.email}
              />
              <FormInput
                name="avatarUrl"
                label="Link ảnh đại diện"
                type="url"
                hint="(không bắt buộc)"
                placeholder="https://..."
                maxLength={AVATAR_URL_MAX}
                value={values.avatarUrl}
                onChange={handleChange}
                error={errors.avatarUrl}
              />

              <div className="mt-4">
                <SubmitButton loading={saving} loadingText="Đang lưu...">
                  Lưu thay đổi
                </SubmitButton>
              </div>
            </form>
          </div>
        </div>
      </div>
    </div>
  )
}

export default UserEditPage
