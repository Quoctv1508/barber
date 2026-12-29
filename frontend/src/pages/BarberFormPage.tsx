// Trang tạo / sửa thợ (admin), một component cho hai đường dẫn:
// - /admin/barbers/new       -> POST /api/admin/barbers, xong quay về danh sách
// - /admin/barbers/:id/edit  -> GET rồi PUT /api/admin/barbers/{id}, ở lại trang
// Khoá / mở khoá làm ở trang danh sách, không làm ở đây.

import type { SubmitEvent } from 'react'
import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { PATHS } from '../auth/paths'
import { ApiError, getErrorMessage } from '../api/api'
import { createBarber, getBarberById, updateBarber } from '../api/barberApi'
import FormInput from '../components/FormInput'
import PasswordInput from '../components/PasswordInput'
import SubmitButton from '../components/SubmitButton'
import { useForm } from '../hooks/useForm'
import type {
  AdminBarber,
  BarberCreateRequest,
  BarberForm,
  BarberUpdateRequest,
} from '../types/barber'
import type { FormErrors } from '../types/form'
import { formatDateTime } from '../utils/format'
import {
  AVATAR_URL_MAX,
  BIO_MAX,
  EMAIL_MAX,
  EXPERIENCE_MAX,
  EXPERIENCE_MIN,
  FULLNAME_MAX,
  PASSWORD_MAX,
  PASSWORD_MIN,
  isUrl,
  validateBarberCreate,
  validateBarberUpdate,
} from '../utils/validators'

const EMPTY_FORM: BarberForm = {
  fullName: '',
  phone: '',
  email: '',
  password: '',
  avatarUrl: '',
  bio: '',
  experienceYears: '0',
}

// AdminBarber (null) -> giá trị ban đầu của form ('')
function toForm(b: AdminBarber): BarberForm {
  return {
    fullName: b.fullName,
    phone: b.phone,
    email: b.email ?? '',
    password: '',
    avatarUrl: b.avatarUrl ?? '',
    bio: b.bio ?? '',
    experienceYears: String(b.experienceYears),
  }
}

// Form -> body gửi server. Ô trống -> null để server lưu null.
function toUpdateRequest(form: BarberForm): BarberUpdateRequest {
  return {
    fullName: form.fullName.trim(),
    email: form.email.trim() || null,
    avatarUrl: form.avatarUrl.trim() || null,
    bio: form.bio.trim() || null,
    experienceYears: Number(form.experienceYears.trim()),
  }
}

function toCreateRequest(form: BarberForm): BarberCreateRequest {
  return {
    ...toUpdateRequest(form),
    phone: form.phone.trim(),
    password: form.password, // không trim mật khẩu
  }
}

// ---------------------------------------------------------------------------
// Trang: có :id trên URL -> chế độ sửa (tải thợ xong mới dựng form), không có -> tạo mới.
// ---------------------------------------------------------------------------
function BarberFormPage() {
  const { id } = useParams()
  const isEdit = id !== undefined
  const barberId = Number(id)
  const validId = Number.isInteger(barberId) && barberId > 0

  const [barber, setBarber] = useState<AdminBarber | null>(null)
  // Lưu kèm id để lỗi của thợ cũ không hiện khi chuyển sang thợ khác
  const [loadError, setLoadError] = useState<{ id: number; message: string } | null>(null)

  useEffect(() => {
    if (!isEdit || !validId) return
    let ignore = false

    getBarberById(barberId)
      .then((res) => { if (!ignore) setBarber(res) })
      .catch((err) => {
        if (!ignore) setLoadError({ id: barberId, message: getErrorMessage(err) })
      })

    return () => { ignore = true }
  }, [isEdit, barberId, validId])

  // Suy ra từ state thay vì setLoading trong effect
  const error = !isEdit
    ? ''
    : !validId
      ? 'Mã thợ không hợp lệ'
      : loadError?.id === barberId ? loadError.message : ''
  const loading = isEdit && !error && barber?.id !== barberId

  return (
    <>
      <div className="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-4">
        <div>
          <h1 className="h3 fw-bold mb-0">{isEdit ? 'Sửa thợ' : 'Thêm thợ'}</h1>
          <p className="text-muted mb-0">
            {isEdit
              ? 'Cập nhật thông tin, giới thiệu và số năm kinh nghiệm'
              : 'Tạo tài khoản đăng nhập cho thợ, thợ được gán vào chi nhánh mặc định'}
          </p>
        </div>
        <Link to={PATHS.adminBarbers} className="btn btn-outline-dark">
          ← Quay lại danh sách
        </Link>
      </div>

      {loading && (
        <div className="text-center py-5">
          <span className="spinner-border" aria-hidden="true" />
        </div>
      )}

      {!loading && error && <div className="alert alert-danger">{error}</div>}

      {!isEdit && <BarberFormCard barber={null} onSaved={() => {}} />}

      {isEdit && !loading && !error && barber && (
        // key: đổi sang thợ khác -> React dựng lại form với dữ liệu mới
        <BarberFormCard key={barber.id} barber={barber} onSaved={setBarber} />
      )}
    </>
  )
}

// ---------------------------------------------------------------------------
// Form: barber = null -> tạo mới, có barber -> sửa
// ---------------------------------------------------------------------------
type BarberFormCardProps = {
  barber: AdminBarber | null
  onSaved: (barber: AdminBarber) => void
}

function BarberFormCard({ barber, onSaved }: BarberFormCardProps) {
  const isEdit = barber !== null
  const navigate = useNavigate()
  const { values, errors, setErrors, handleChange, validateAll } = useForm(
    barber ? toForm(barber) : EMPTY_FORM,
    isEdit ? validateBarberUpdate : validateBarberCreate,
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
      if (barber) {
        const updated = await updateBarber(barber.id, toUpdateRequest(values))
        onSaved(updated)
        setSuccess(true)
      } else {
        await createBarber(toCreateRequest(values))
        // Danh sách xếp id giảm dần -> thợ vừa tạo nằm đầu trang 1
        navigate(PATHS.adminBarbers)
        return
      }
    } catch (err) {
      // 400 (sai dữ liệu) / 409 (SĐT hoặc email trùng) -> hiện lỗi dưới đúng ô
      if (err instanceof ApiError && Object.keys(err.fieldErrors).length > 0) {
        setErrors(err.fieldErrors as FormErrors<BarberForm>)
      } else {
        setServerError(getErrorMessage(err))
      }
    }
    setSaving(false)
  }

  const avatarPreview = values.avatarUrl.trim()
  const initial = values.fullName.trim().charAt(0).toUpperCase() || '?'

  return (
    <div className="card shadow-sm border-0">
      <div className="card-body p-4">
        {serverError && <div className="alert alert-danger">{serverError}</div>}
        {success && <div className="alert alert-success">Cập nhật thành công!</div>}

        <div className="row g-4">
          {/* Cột trái: ảnh + thông tin không sửa ở đây */}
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
                {initial}
              </div>
            )}
            {barber && (
              <>
                <div className="fw-semibold">{barber.fullName}</div>
                <div className="text-muted small mb-2">#{barber.id}</div>
                <div className="mb-2">
                  {barber.active ? (
                    <span className="badge text-bg-success">Hoạt động</span>
                  ) : (
                    <span className="badge text-bg-light text-muted border">Đã khoá</span>
                  )}
                </div>
                <div className="text-muted small">
                  <div>Chi nhánh: {barber.branchName}</div>
                  <div>
                    Đánh giá:{' '}
                    {barber.ratingCount > 0
                      ? `${barber.ratingAvg.toFixed(1)} (${barber.ratingCount})`
                      : 'Chưa có'}
                  </div>
                  <div>Ngày tạo: {formatDateTime(barber.createdAt)}</div>
                </div>
              </>
            )}
          </div>

          {/* Cột phải: form */}
          <div className="col-md-8">
            <form noValidate onSubmit={handleSubmit}>
              {barber ? (
                <FormInput
                  name="phone"
                  label="Số điện thoại"
                  hint="(không thể thay đổi)"
                  value={barber.phone}
                  disabled
                  readOnly
                />
              ) : (
                <FormInput
                  name="phone"
                  label="Số điện thoại"
                  hint="(dùng để đăng nhập)"
                  required
                  type="tel"
                  inputMode="numeric"
                  placeholder="0912345678"
                  maxLength={10}
                  autoComplete="off"
                  value={values.phone}
                  onChange={handleChange}
                  error={errors.phone}
                />
              )}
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
              {!barber && (
                <PasswordInput
                  name="password"
                  label="Mật khẩu"
                  required
                  placeholder={`${PASSWORD_MIN}-${PASSWORD_MAX} ký tự`}
                  autoComplete="new-password"
                  maxLength={PASSWORD_MAX}
                  value={values.password}
                  onChange={handleChange}
                  error={errors.password}
                />
              )}
              <FormInput
                name="email"
                label="Email"
                type="email"
                hint="(không bắt buộc)"
                placeholder="tho@example.com"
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
              <FormInput
                name="experienceYears"
                label="Số năm kinh nghiệm"
                required
                type="number"
                inputMode="numeric"
                min={EXPERIENCE_MIN}
                max={EXPERIENCE_MAX}
                step={1}
                value={values.experienceYears}
                onChange={handleChange}
                error={errors.experienceYears}
              />

              {/* FormInput chỉ dựng <input>, giới thiệu cần nhiều dòng nên viết textarea riêng */}
              <div className="mb-3">
                <label htmlFor="bio" className="form-label">
                  Giới thiệu <span className="text-muted small">(không bắt buộc)</span>
                </label>
                <textarea
                  id="bio"
                  name="bio"
                  rows={4}
                  className={`form-control ${errors.bio ? 'is-invalid' : ''}`}
                  aria-invalid={!!errors.bio}
                  placeholder="Chuyên fade, undercut..."
                  maxLength={BIO_MAX}
                  value={values.bio}
                  onChange={handleChange}
                />
                <div className="invalid-feedback">{errors.bio}</div>
                <div className="form-text text-end">
                  {values.bio.length}/{BIO_MAX}
                </div>
              </div>

              <div className="mt-4">
                <SubmitButton
                  loading={saving}
                  loadingText={isEdit ? 'Đang lưu...' : 'Đang tạo...'}
                >
                  {isEdit ? 'Lưu thay đổi' : 'Tạo thợ'}
                </SubmitButton>
              </div>
            </form>
          </div>
        </div>
      </div>
    </div>
  )
}

export default BarberFormPage
