// Trang thêm / sửa dịch vụ (admin), một component cho hai đường dẫn:
// - /admin/services/new       -> POST /api/admin/services, xong quay về danh sách
// - /admin/services/:id/edit  -> GET rồi PUT /api/admin/services/{id}, ở lại trang
// Cả hai đều tải GET /api/admin/service-categories để chọn nhóm.
// Tắt / bật dịch vụ làm ở trang danh sách, không làm ở đây.

import type { SubmitEvent } from 'react'
import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { PATHS } from '../auth/paths'
import { ApiError, getErrorMessage } from '../api/api'
import {
  createService,
  getServiceById,
  getServiceCategories,
  updateService,
} from '../api/serviceApi'
import FormInput from '../components/FormInput'
import SubmitButton from '../components/SubmitButton'
import { useForm } from '../hooks/useForm'
import type { FormErrors } from '../types/form'
import type { AdminService, ServiceCategory, ServiceForm, ServiceRequest } from '../types/service'
import { formatDateTime, formatVnd } from '../utils/format'
import {
  DURATION_MAX,
  DURATION_MIN,
  PRICE_MAX_DIGITS,
  SERVICE_DESCRIPTION_MAX,
  SERVICE_IMAGE_URL_MAX,
  SERVICE_NAME_MAX,
  isUrl,
  validateService,
} from '../utils/validators'

const EMPTY_FORM: ServiceForm = {
  categoryId: '',
  name: '',
  description: '',
  price: '',
  durationMinutes: '30',
  imageUrl: '',
}

// AdminService (null) -> giá trị ban đầu của form ('')
function toForm(s: AdminService): ServiceForm {
  return {
    categoryId: s.categoryId === null ? '' : String(s.categoryId),
    name: s.name,
    description: s.description ?? '',
    price: String(s.price),
    durationMinutes: String(s.durationMinutes),
    imageUrl: s.imageUrl ?? '',
  }
}

// Form -> body gửi server. Ô trống -> null.
function toRequest(form: ServiceForm): ServiceRequest {
  return {
    categoryId: form.categoryId === '' ? null : Number(form.categoryId),
    name: form.name.trim(),
    description: form.description.trim() || null,
    price: Number(form.price.trim()),
    durationMinutes: Number(form.durationMinutes.trim()),
    imageUrl: form.imageUrl.trim() || null,
  }
}

// Dữ liệu cần trước khi dựng form, gắn với key ('new' hoặc id) để không lẫn khi đổi trang
type Loaded = {
  key: string
  service: AdminService | null
  categories: ServiceCategory[]
}

// ---------------------------------------------------------------------------
// Trang: có :id trên URL -> chế độ sửa, không có -> thêm mới. Tải xong mới dựng form.
// ---------------------------------------------------------------------------
function ServiceFormPage() {
  const { id } = useParams()
  const isEdit = id !== undefined
  const serviceId = Number(id)
  const validId = !isEdit || (Number.isInteger(serviceId) && serviceId > 0)
  const key = isEdit ? String(serviceId) : 'new'

  const [loaded, setLoaded] = useState<Loaded | null>(null)
  const [loadError, setLoadError] = useState<{ key: string; message: string } | null>(null)
  const [reloadCount, setReloadCount] = useState(0) // bấm "Thử lại" -> tải lại

  useEffect(() => {
    if (!validId) return
    let ignore = false

    Promise.all([getServiceCategories(), isEdit ? getServiceById(serviceId) : Promise.resolve(null)])
      .then(([categories, service]) => {
        if (!ignore) setLoaded({ key, service, categories })
      })
      .catch((err) => {
        if (!ignore) setLoadError({ key, message: getErrorMessage(err) })
      })

    return () => { ignore = true }
  }, [isEdit, serviceId, validId, key, reloadCount])

  // Suy ra từ state thay vì setLoading trong effect
  const error = !validId ? 'Mã dịch vụ không hợp lệ' : loadError?.key === key ? loadError.message : ''
  const ready = loaded?.key === key ? loaded : null
  const loading = !error && !ready

  function retry() {
    setLoadError(null)
    setReloadCount((n) => n + 1)
  }

  return (
    <>
      <div className="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-4">
        <div>
          <h1 className="h3 fw-bold mb-0">{isEdit ? 'Sửa dịch vụ' : 'Thêm dịch vụ'}</h1>
          <p className="text-muted mb-0">Tên, nhóm, giá (VND) và thời lượng của dịch vụ</p>
        </div>
        <Link to={PATHS.adminServices} className="btn btn-outline-dark">
          ← Quay lại danh sách
        </Link>
      </div>

      {loading && (
        <div className="text-center py-5">
          <span className="spinner-border" aria-hidden="true" />
        </div>
      )}

      {!loading && error && (
        <div className="alert alert-danger d-flex flex-wrap align-items-center justify-content-between gap-2">
          <span>{error}</span>
          {validId && (
            <button type="button" className="btn btn-sm btn-outline-danger" onClick={retry}>
              Thử lại
            </button>
          )}
        </div>
      )}

      {!loading && !error && ready && (
        // key: đổi sang dịch vụ khác -> React dựng lại form với dữ liệu mới
        <ServiceFormCard
          key={ready.key}
          service={ready.service}
          categories={ready.categories}
          onSaved={(service) => setLoaded({ ...ready, service })}
        />
      )}
    </>
  )
}

// ---------------------------------------------------------------------------
// Form: service = null -> thêm mới, có service -> sửa
// ---------------------------------------------------------------------------
type ServiceFormCardProps = {
  service: AdminService | null
  categories: ServiceCategory[]
  onSaved: (service: AdminService) => void
}

function ServiceFormCard({ service, categories, onSaved }: ServiceFormCardProps) {
  const navigate = useNavigate()
  const { values, errors, setErrors, handleChange, validateAll } = useForm(
    service ? toForm(service) : EMPTY_FORM,
    validateService,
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
      if (service) {
        const updated = await updateService(service.id, toRequest(values))
        onSaved(updated)
        setSuccess(true)
      } else {
        await createService(toRequest(values))
        // Danh sách xếp id giảm dần -> dịch vụ vừa thêm nằm đầu trang 1
        navigate(PATHS.adminServices)
        return
      }
    } catch (err) {
      // 400 (sai dữ liệu, nhóm không tồn tại) -> hiện lỗi dưới đúng ô
      if (err instanceof ApiError && Object.keys(err.fieldErrors).length > 0) {
        setErrors(err.fieldErrors as FormErrors<ServiceForm>)
      } else {
        setServerError(getErrorMessage(err))
      }
    }
    setSaving(false)
  }

  const price = values.price.trim()
  const pricePreview = /^\d+$/.test(price) && !errors.price ? `= ${formatVnd(Number(price))}` : undefined
  const imagePreview = values.imageUrl.trim()

  return (
    <div className="card shadow-sm border-0">
      <div className="card-body p-4">
        {serverError && <div className="alert alert-danger">{serverError}</div>}
        {success && <div className="alert alert-success">Cập nhật thành công!</div>}

        <div className="row g-4">
          {/* Cột trái: ảnh + thông tin không sửa ở đây */}
          <div className="col-md-4 text-center">
            {imagePreview && isUrl(imagePreview) ? (
              <img
                src={imagePreview}
                alt="Ảnh dịch vụ"
                className="rounded border mb-3"
                style={{ width: 160, height: 120, objectFit: 'cover' }}
              />
            ) : (
              <div
                className="rounded bg-secondary-subtle text-secondary d-inline-flex align-items-center justify-content-center mb-3"
                style={{ width: 160, height: 120 }}
              >
                Chưa có ảnh
              </div>
            )}
            {service && (
              <>
                <div className="fw-semibold">{service.name}</div>
                <div className="text-muted small mb-2">#{service.id}</div>
                <div className="mb-2">
                  {service.active ? (
                    <span className="badge text-bg-success">Đang bật</span>
                  ) : (
                    <span className="badge text-bg-light text-muted border">Đã tắt</span>
                  )}
                </div>
                <div className="text-muted small">Ngày tạo: {formatDateTime(service.createdAt)}</div>
              </>
            )}
          </div>

          {/* Cột phải: form */}
          <div className="col-md-8">
            <form noValidate onSubmit={handleSubmit}>
              <FormInput
                name="name"
                label="Tên dịch vụ"
                required
                placeholder="Cắt tóc nam"
                maxLength={SERVICE_NAME_MAX}
                value={values.name}
                onChange={handleChange}
                error={errors.name}
              />

              {/* FormInput chỉ dựng <input> -> select viết riêng, cùng kiểu Bootstrap */}
              <div className="mb-3">
                <label htmlFor="categoryId" className="form-label">
                  Nhóm dịch vụ <span className="text-muted small">(không bắt buộc)</span>
                </label>
                <select
                  id="categoryId"
                  name="categoryId"
                  className={`form-select ${errors.categoryId ? 'is-invalid' : ''}`}
                  aria-invalid={!!errors.categoryId}
                  value={values.categoryId}
                  onChange={handleChange}
                >
                  <option value="">Không có nhóm</option>
                  {categories.map((c) => (
                    <option key={c.id} value={String(c.id)}>
                      {c.name}
                    </option>
                  ))}
                </select>
                <div className="invalid-feedback">{errors.categoryId}</div>
              </div>

              <div className="row g-3">
                <div className="col-sm-6">
                  <FormInput
                    name="price"
                    label="Giá (VND)"
                    required
                    hint={pricePreview}
                    inputMode="numeric"
                    placeholder="100000"
                    maxLength={PRICE_MAX_DIGITS}
                    value={values.price}
                    onChange={handleChange}
                    error={errors.price}
                  />
                </div>
                <div className="col-sm-6">
                  <FormInput
                    name="durationMinutes"
                    label="Thời lượng (phút)"
                    required
                    type="number"
                    inputMode="numeric"
                    min={DURATION_MIN}
                    max={DURATION_MAX}
                    step={1}
                    value={values.durationMinutes}
                    onChange={handleChange}
                    error={errors.durationMinutes}
                  />
                </div>
              </div>

              <FormInput
                name="imageUrl"
                label="Link ảnh"
                type="url"
                hint="(không bắt buộc)"
                placeholder="https://..."
                maxLength={SERVICE_IMAGE_URL_MAX}
                value={values.imageUrl}
                onChange={handleChange}
                error={errors.imageUrl}
              />

              <div className="mb-3">
                <label htmlFor="description" className="form-label">
                  Mô tả <span className="text-muted small">(không bắt buộc)</span>
                </label>
                <textarea
                  id="description"
                  name="description"
                  rows={4}
                  className={`form-control ${errors.description ? 'is-invalid' : ''}`}
                  aria-invalid={!!errors.description}
                  placeholder="Cắt, tạo kiểu theo khuôn mặt..."
                  maxLength={SERVICE_DESCRIPTION_MAX}
                  value={values.description}
                  onChange={handleChange}
                />
                <div className="invalid-feedback">{errors.description}</div>
                <div className="form-text text-end">
                  {values.description.length}/{SERVICE_DESCRIPTION_MAX}
                </div>
              </div>

              <div className="mt-4">
                <SubmitButton loading={saving} loadingText={service ? 'Đang lưu...' : 'Đang thêm...'}>
                  {service ? 'Lưu thay đổi' : 'Thêm dịch vụ'}
                </SubmitButton>
              </div>
            </form>
          </div>
        </div>
      </div>
    </div>
  )
}

export default ServiceFormPage
