// Phần "Ngày nghỉ" trên trang lịch làm của thợ (admin):
// GET / POST /api/admin/barbers/{id}/time-off, DELETE /{timeOffId} (xoá hẳn, có hỏi xác nhận).
// Tải riêng với lịch làm tuần: lỗi ở phần này không chặn việc sửa lịch làm.

import type { ChangeEvent, SubmitEvent } from 'react'
import { useEffect, useState } from 'react'
import { ApiError, getErrorMessage } from '../api/api'
import { createTimeOff, deleteTimeOff, getTimeOff } from '../api/scheduleApi'
import { useForm } from '../hooks/useForm'
import type { TimeOff, TimeOffForm } from '../types/schedule'
import { timeOptions, type ScheduleLimits } from '../utils/schedule'
import {
  emptyTimeOffForm,
  formatTimeOffRange,
  mapTimeOffServerErrors,
  TIME_OFF_REASON_MAX,
  timeOffFormToRequest,
  validateTimeOff,
} from '../utils/timeOff'
import ConfirmDialog from './ConfirmDialog'
import FormInput from './FormInput'
import SubmitButton from './SubmitButton'
import TimeSelect from './TimeSelect'

type LoadResult = { attempt: number; items: TimeOff[] | null; error: string }

type Props = {
  barberId: number
  limits: ScheduleLimits // giờ mở cửa + bước slot, lấy từ API lịch làm (không viết cứng)
}

function TimeOffSection({ barberId, limits }: Props) {
  const [attempt, setAttempt] = useState(0) // tăng -> tải lại danh sách
  const [result, setResult] = useState<LoadResult | null>(null)

  // Khoảng nghỉ đang chờ xác nhận xoá
  const [target, setTarget] = useState<TimeOff | null>(null)
  const [deleting, setDeleting] = useState(false)
  const [notice, setNotice] = useState<{ type: 'success' | 'danger'; text: string } | null>(null)

  useEffect(() => {
    let ignore = false
    getTimeOff(barberId)
      .then((items) => {
        if (!ignore) setResult({ attempt, items, error: '' })
      })
      .catch((err) => {
        if (!ignore) setResult({ attempt, items: null, error: getErrorMessage(err) })
      })
    return () => {
      ignore = true
    }
  }, [barberId, attempt])

  // Suy ra từ state thay vì setLoading trong effect. Đang tải lại thì vẫn hiện danh sách cũ.
  const loading = result?.attempt !== attempt
  const items = result?.items ?? null
  const loadError = !loading && result ? result.error : ''
  const reload = () => setAttempt((n) => n + 1)

  function handleCreated(created: TimeOff) {
    setNotice({ type: 'success', text: `Đã thêm khoảng nghỉ ${formatTimeOffRange(created)}.` })
    reload() // lấy lại từ server để đúng thứ tự và bỏ khoảng đã kết thúc
  }

  async function confirmDelete() {
    if (!target) return
    setDeleting(true)
    try {
      await deleteTimeOff(barberId, target.id)
      setNotice({ type: 'success', text: `Đã xoá khoảng nghỉ ${formatTimeOffRange(target)}.` })
    } catch (err) {
      // 404: đã bị xoá ở nơi khác -> báo và tải lại cho khớp
      const text =
        err instanceof ApiError && err.status === 404
          ? 'Khoảng nghỉ này không còn nữa, danh sách đã được tải lại.'
          : getErrorMessage(err)
      setNotice({ type: 'danger', text })
    } finally {
      setDeleting(false)
      setTarget(null)
      reload()
    }
  }

  return (
    <section className="mt-5" aria-labelledby="time-off-title">
      <h2 id="time-off-title" className="h5 fw-bold mb-1">
        Ngày nghỉ / bận đột xuất
      </h2>
      <p className="text-muted small mb-3">
        Trong các khoảng này khách không đặt được lịch với thợ, dù trùng ca làm. Khoảng nghỉ có thể kéo dài nhiều ngày.
      </p>

      {notice && (
        <div className={`alert alert-${notice.type} d-flex justify-content-between align-items-start gap-2`}>
          <span>{notice.text}</span>
          <button type="button" className="btn-close" aria-label="Đóng" onClick={() => setNotice(null)} />
        </div>
      )}

      <div className="row g-4">
        <div className="col-12 col-lg-7">
          <div className="card shadow-sm border-0">
            {loading && !items && (
              <div className="text-center py-4">
                <span className="spinner-border spinner-border-sm" role="status">
                  <span className="visually-hidden">Đang tải...</span>
                </span>
              </div>
            )}

            {loadError && (
              <div className="alert alert-danger m-3 d-flex flex-wrap align-items-center justify-content-between gap-2">
                <span>{loadError}</span>
                <button type="button" className="btn btn-sm btn-outline-danger" onClick={reload}>
                  Thử lại
                </button>
              </div>
            )}

            {items && items.length === 0 && !loadError && (
              <div className="text-center text-muted py-4">Chưa có khoảng nghỉ nào sắp tới</div>
            )}

            {items && items.length > 0 && (
              <ul className={`list-group list-group-flush ${loading ? 'opacity-50' : ''}`}>
                {items.map((t) => (
                  <li key={t.id} className="list-group-item d-flex flex-wrap align-items-center gap-2 py-3">
                    <div className="me-auto">
                      <div className="fw-semibold">{formatTimeOffRange(t)}</div>
                      {t.reason && <div className="text-muted small text-break">{t.reason}</div>}
                    </div>
                    <button
                      type="button"
                      className="btn btn-sm btn-outline-danger"
                      disabled={loading}
                      onClick={() => setTarget(t)}
                    >
                      Xoá
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>

        <div className="col-12 col-lg-5">
          <TimeOffCreateForm barberId={barberId} limits={limits} onCreated={handleCreated} />
        </div>
      </div>

      <ConfirmDialog
        show={target !== null}
        title="Xoá khoảng nghỉ"
        confirmText={deleting ? 'Đang xoá...' : 'Xoá'}
        cancelText="Giữ lại"
        loading={deleting}
        onConfirm={confirmDelete}
        onCancel={() => setTarget(null)}
      >
        Xoá khoảng nghỉ <strong>{target && formatTimeOffRange(target)}</strong>? Sau khi xoá, khách đặt được lịch với
        thợ trong khoảng này (nếu trùng ca làm).
      </ConfirmDialog>
    </section>
  )
}

// ---------------------------------------------------------------------------
// Form thêm khoảng nghỉ: mỗi đầu "Từ" / "Đến" là ô ngày (lịch của trình duyệt) + ô giờ (mốc theo bước slot)
// ---------------------------------------------------------------------------
type FormProps = Props & { onCreated: (t: TimeOff) => void }

function TimeOffCreateForm({ barberId, limits, onCreated }: FormProps) {
  const validate = (v: TimeOffForm) => validateTimeOff(v, limits.stepMinutes)
  const { values, errors, setErrors, handleChange, setField, validateAll, reset } = useForm(
    emptyTimeOffForm(limits.openTime, limits.closeTime),
    validate,
  )
  const [saving, setSaving] = useState(false)
  const [serverError, setServerError] = useState('')
  const hourOptions = timeOptions(limits.openTime, limits.closeTime, limits.stepMinutes)

  // Chọn ngày bắt đầu: ngày kết thúc chưa có hoặc đang sớm hơn -> tự điền bằng ngày bắt đầu
  function handleStartDate(e: ChangeEvent<HTMLInputElement>) {
    handleChange(e)
    const start = e.target.value
    if (start && (!values.endDate || values.endDate < start)) setField('endDate', start)
  }

  async function handleSubmit(e: SubmitEvent<HTMLFormElement>) {
    e.preventDefault()
    setServerError('')
    if (!validateAll()) return

    setSaving(true)
    try {
      const created = await createTimeOff(barberId, timeOffFormToRequest(values))
      reset()
      onCreated(created)
    } catch (err) {
      // 400 (sai dữ liệu, đã kết thúc) / 409 (trùng khoảng nghỉ khác) -> lỗi dưới đúng dòng, giữ dữ liệu đã nhập
      if (err instanceof ApiError && Object.keys(err.fieldErrors).length > 0) {
        setErrors(mapTimeOffServerErrors(err.fieldErrors))
      } else {
        setServerError(getErrorMessage(err))
      }
    } finally {
      setSaving(false)
    }
  }

  // Một dòng "Từ" / "Đến": ô ngày + ô giờ, lỗi của cả dòng hiện bên dưới
  const renderSide = (side: 'start' | 'end', label: string) => {
    const dateName = side === 'start' ? 'startDate' : 'endDate'
    const timeName = side === 'start' ? 'startTime' : 'endTime'
    const error = errors[dateName] ?? errors[timeName]
    return (
      <div className="mb-3">
        <label htmlFor={`timeoff-${dateName}`} className="form-label">
          {label} <span className="text-danger">*</span>
        </label>
        <div className="d-flex gap-2">
          <input
            id={`timeoff-${dateName}`}
            name={dateName}
            type="date"
            className={`form-control ${error ? 'is-invalid' : ''}`}
            value={values[dateName]}
            min={side === 'end' ? values.startDate || undefined : undefined}
            aria-invalid={!!error}
            onChange={side === 'start' ? handleStartDate : handleChange}
          />
          <TimeSelect
            name={timeName}
            style={{ width: 110, flexShrink: 0 }}
            value={values[timeName]}
            options={hourOptions}
            invalid={!!error}
            aria-label={`Giờ ${label.toLowerCase()}`}
            onChange={handleChange}
          />
        </div>
        {error && <div className="small text-danger mt-1">{error}</div>}
      </div>
    )
  }

  return (
    <div className="card shadow-sm border-0">
      <div className="card-body">
        <h3 className="h6 fw-bold mb-3">Thêm khoảng nghỉ</h3>
        {serverError && <div className="alert alert-danger">{serverError}</div>}
        <form noValidate onSubmit={handleSubmit}>
          {renderSide('start', 'Từ')}
          {renderSide('end', 'Đến')}
          <FormInput
            name="reason"
            label="Lý do"
            hint="(không bắt buộc)"
            placeholder="Nghỉ phép, ốm, việc riêng..."
            maxLength={TIME_OFF_REASON_MAX}
            value={values.reason}
            onChange={handleChange}
            error={errors.reason}
          />
          <SubmitButton loading={saving} loadingText="Đang thêm...">
            Thêm khoảng nghỉ
          </SubmitButton>
        </form>
      </div>
    </div>
  )
}

export default TimeOffSection
