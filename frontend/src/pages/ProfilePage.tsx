// Hồ sơ của chính người đang đăng nhập: GET / PUT /api/me (id lấy từ JWT phía server).
// Sửa được họ tên, email, ảnh đại diện. Số điện thoại (dùng để đăng nhập) và vai trò chỉ xem.
// Lưu xong cập nhật luôn user trong AuthContext -> tên / ảnh trên menu đổi ngay.

import type { SubmitEvent } from 'react'
import { useEffect, useState } from 'react'
import { ApiError, getErrorMessage } from '../api/api'
import { getMe, updateMe } from '../api/meApi'
import { useAuth } from '../auth/authContext'
import FormInput from '../components/FormInput'
import SubmitButton from '../components/SubmitButton'
import { useForm } from '../hooks/useForm'
import type { UserResponse, UserUpdateForm } from '../types/auth'
import type { FormErrors } from '../types/form'
import { ROLE_LABEL, userFormToRequest, userToForm } from '../utils/userForm'
import { AVATAR_URL_MAX, EMAIL_MAX, FULLNAME_MAX, isUrl, validateUserUpdate } from '../utils/validators'

// Kết quả tải gần nhất, gắn với lần tải (bấm "Thử lại" thì tăng attempt)
type LoadResult = {
  attempt: number
  user: UserResponse | null
  error: string
}

function ProfilePage() {
  const { setCurrentUser } = useAuth()
  const [attempt, setAttempt] = useState(0)
  const [result, setResult] = useState<LoadResult | null>(null)

  // Tải lại từ server thay vì dùng user trong AuthContext: lấy dữ liệu mới nhất
  // (ví dụ admin vừa sửa hồ sơ của mình ở máy khác)
  useEffect(() => {
    let ignore = false

    getMe()
      .then((user) => {
        if (!ignore) setResult({ attempt, user, error: '' })
      })
      .catch((err) => {
        if (!ignore) setResult({ attempt, user: null, error: getErrorMessage(err) })
      })

    return () => {
      ignore = true
    }
  }, [attempt])

  // Suy ra từ state thay vì setLoading trong effect
  const loading = result?.attempt !== attempt
  const error = !loading && result ? result.error : ''
  const user = !loading && result ? result.user : null

  function handleSaved(updated: UserResponse) {
    setResult((prev) => (prev ? { ...prev, user: updated } : prev))
    setCurrentUser(updated)
  }

  return (
    <div className="mx-auto" style={{ maxWidth: 860 }}>
      <div className="mb-4">
        <h1 className="h3 fw-bold mb-1">Hồ sơ của tôi</h1>
        <p className="text-muted mb-0">Cập nhật họ tên, email và ảnh đại diện</p>
      </div>

      {loading && (
        <div className="text-center py-5">
          <span className="spinner-border" role="status">
            <span className="visually-hidden">Đang tải...</span>
          </span>
        </div>
      )}

      {error && (
        <div className="alert alert-danger d-flex flex-wrap align-items-center justify-content-between gap-2">
          <span>{error}</span>
          <button type="button" className="btn btn-sm btn-outline-danger" onClick={() => setAttempt((n) => n + 1)}>
            Thử lại
          </button>
        </div>
      )}

      {/* key: tải lại (Thử lại) -> dựng lại form với dữ liệu mới */}
      {user && <ProfileForm key={result?.attempt} user={user} onSaved={handleSaved} />}
    </div>
  )
}

type ProfileFormProps = {
  user: UserResponse
  onSaved: (user: UserResponse) => void
}

function ProfileForm({ user, onSaved }: ProfileFormProps) {
  const { values, errors, setErrors, handleChange, validateAll } = useForm(userToForm(user), validateUserUpdate)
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
      const updated = await updateMe(userFormToRequest(values))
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
  const initial = (values.fullName.trim() || user.fullName).charAt(0).toUpperCase() || '?'

  return (
    <div className="card shadow-sm border-0">
      <div className="card-body p-4">
        {serverError && <div className="alert alert-danger">{serverError}</div>}
        {success && <div className="alert alert-success">Đã lưu hồ sơ.</div>}

        <div className="row g-4">
          {/* Cột trái: ảnh xem trước + thông tin không sửa được */}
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
                aria-hidden="true"
              >
                {initial}
              </div>
            )}
            <div className="fw-semibold">{user.fullName}</div>
            <span className="badge rounded-pill text-bg-secondary mt-2">{ROLE_LABEL[user.role]}</span>
          </div>

          {/* Cột phải: form */}
          <div className="col-md-8">
            <form noValidate onSubmit={handleSubmit}>
              <FormInput
                name="phone"
                label="Số điện thoại"
                hint="(dùng để đăng nhập, không thể thay đổi)"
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

export default ProfilePage
