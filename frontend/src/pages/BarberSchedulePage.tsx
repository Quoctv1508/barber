// Lịch làm tuần của 1 thợ (admin): GET / PUT /api/admin/barbers/{id}/working-hours.
// Sửa trên màn hình rồi bấm "Lưu lịch làm" một lần: server thay toàn bộ ca cũ.
// Giờ mở cửa và bước slot lấy từ server (không viết cứng). Luật kiểm tra: DATABASE.md mục 4.7.
// Bên dưới là phần ngày nghỉ (TimeOffSection), tải và lưu riêng.

import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ApiError, getErrorMessage } from '../api/api'
import { getBarberById } from '../api/barberApi'
import { getWorkingHours, replaceWorkingHours } from '../api/scheduleApi'
import { PATHS } from '../auth/paths'
import ConfirmDialog from '../components/ConfirmDialog'
import TimeOffSection from '../components/TimeOffSection'
import TimeSelect from '../components/TimeSelect'
import type { AdminBarber } from '../types/barber'
import type { WorkingHoursResponse } from '../types/schedule'
import { formatDuration } from '../utils/format'
import {
  copyDayTo,
  DAYS,
  fromResponse,
  isSameSchedule,
  mapServerErrors,
  newShiftKey,
  suggestShift,
  timeOptions,
  toRequest,
  totalMinutes,
  validateShifts,
  type ScheduleLimits,
  type ShiftDraft,
  type ShiftErrors,
  type ShiftField,
} from '../utils/schedule'

type Loaded = { key: string; barber: AdminBarber; hours: WorkingHoursResponse }

function BarberSchedulePage() {
  const { id } = useParams()
  const barberId = Number(id)
  const validId = Number.isInteger(barberId) && barberId > 0
  const key = String(barberId)

  const [loaded, setLoaded] = useState<Loaded | null>(null)
  const [loadError, setLoadError] = useState<{ key: string; message: string } | null>(null)
  const [reloadCount, setReloadCount] = useState(0) // bấm "Thử lại" -> tải lại

  useEffect(() => {
    if (!validId) return
    let ignore = false

    Promise.all([getBarberById(barberId), getWorkingHours(barberId)])
      .then(([barber, hours]) => {
        if (!ignore) setLoaded({ key, barber, hours })
      })
      .catch((err) => {
        if (!ignore) setLoadError({ key, message: getErrorMessage(err) })
      })

    return () => {
      ignore = true
    }
  }, [barberId, validId, key, reloadCount])

  // Suy ra từ state thay vì setLoading trong effect
  const error = !validId ? 'Mã thợ không hợp lệ' : loadError?.key === key ? loadError.message : ''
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
          <h1 className="h3 fw-bold mb-0">Lịch làm{ready && <> · {ready.barber.fullName}</>}</h1>
          <p className="text-muted mb-0">Ca làm cố định hằng tuần và các ngày nghỉ đột xuất của thợ.</p>
        </div>
        <Link to={PATHS.adminBarbers} className="btn btn-outline-dark">
          ← Quay lại danh sách
        </Link>
      </div>

      {loading && (
        <div className="text-center py-5">
          <span className="spinner-border" role="status">
            <span className="visually-hidden">Đang tải...</span>
          </span>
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
        // key: đổi sang thợ khác / tải lại -> dựng lại form với dữ liệu mới
        <>
          <WorkingHoursEditor key={`${ready.key}-${reloadCount}`} barber={ready.barber} initial={ready.hours} />
          <TimeOffSection key={ready.key} barberId={ready.barber.id} limits={ready.hours} />
        </>
      )}
    </>
  )
}

// ---------------------------------------------------------------------------
// Form lịch làm tuần
// ---------------------------------------------------------------------------
type EditorProps = { barber: AdminBarber; initial: WorkingHoursResponse }

function WorkingHoursEditor({ barber, initial }: EditorProps) {
  const [saved, setSaved] = useState(() => fromResponse(initial))
  const [draft, setDraft] = useState(saved)
  const [errors, setErrors] = useState<ShiftErrors>({})
  const [formError, setFormError] = useState('')
  const [saving, setSaving] = useState(false)
  const [success, setSuccess] = useState(false)
  // Hộp "Chép sang ngày khác": ngày nguồn và các ngày đích đang chọn
  const [copyFrom, setCopyFrom] = useState<number | null>(null)
  const [copyTargets, setCopyTargets] = useState<number[]>([])

  const limits: ScheduleLimits = initial // giờ mở cửa + bước slot không đổi khi lưu
  const dirty = !isSameSchedule(draft, saved)
  // Mốc giờ chọn được: trong giờ mở cửa, theo bước slot (08:00, 08:15 ... 21:00)
  const hourOptions = timeOptions(limits.openTime, limits.closeTime, limits.stepMinutes)

  // Mọi thay đổi trên form: bỏ thông báo "đã lưu" cũ
  function change(next: ShiftDraft[]) {
    setDraft(next)
    setSuccess(false)
    setFormError('')
  }

  function updateShift(key: string, field: ShiftField, value: string) {
    change(draft.map((s) => (s.key === key ? { ...s, [field]: value } : s)))
    setErrors((prev) => (prev[key] ? { ...prev, [key]: { ...prev[key], [field]: undefined } } : prev))
  }

  function removeShift(key: string) {
    change(draft.filter((s) => s.key !== key))
    setErrors((prev) => {
      const next = { ...prev }
      delete next[key]
      return next
    })
  }

  function addShift(day: number) {
    const suggestion = suggestShift(draft.filter((s) => s.dayOfWeek === day), limits)
    if (!suggestion) return
    change([...draft, { key: newShiftKey(), dayOfWeek: day, ...suggestion }])
  }

  function openCopy(day: number) {
    setCopyFrom(day)
    setCopyTargets(DAYS.map((d) => d.value).filter((d) => d !== day))
  }

  function toggleTarget(day: number) {
    setCopyTargets((prev) => (prev.includes(day) ? prev.filter((d) => d !== day) : [...prev, day]))
  }

  function confirmCopy() {
    if (copyFrom === null) return
    change(copyDayTo(draft, copyFrom, copyTargets))
    // Lỗi của các ca bị thay không còn ý nghĩa -> kiểm tra lại khi lưu
    setErrors({})
    setCopyFrom(null)
  }

  function undo() {
    change(saved)
    setErrors({})
  }

  async function save() {
    setSuccess(false)
    const clientErrors = validateShifts(draft, limits)
    setErrors(clientErrors)
    if (Object.keys(clientErrors).length > 0) {
      setFormError('Có ca làm chưa hợp lệ, vui lòng sửa các ô báo đỏ.')
      return
    }

    const { body, keys } = toRequest(draft)
    setSaving(true)
    setFormError('')
    try {
      const res = await replaceWorkingHours(barber.id, body)
      const fresh = fromResponse(res)
      setSaved(fresh)
      setDraft(fresh)
      setErrors({})
      setSuccess(true)
    } catch (err) {
      // 400: gắn lỗi về đúng ô giờ; dữ liệu trên form giữ nguyên để sửa tiếp
      if (err instanceof ApiError && Object.keys(err.fieldErrors).length > 0) {
        const { byShift, other } = mapServerErrors(err.fieldErrors, keys)
        setErrors(byShift)
        setFormError(other[0] ?? 'Có ca làm chưa hợp lệ, vui lòng sửa các ô báo đỏ.')
      } else {
        setFormError(getErrorMessage(err))
      }
    } finally {
      setSaving(false)
    }
  }

  const copyFromLabel = DAYS.find((d) => d.value === copyFrom)?.label ?? ''

  return (
    <>
      <div className="d-flex flex-wrap gap-2 mb-3 small">
        <span className="badge text-bg-light border">
          Giờ mở cửa {limits.openTime}–{limits.closeTime}
        </span>
        <span className="badge text-bg-light border">Bước {limits.stepMinutes} phút</span>
        <span className="badge text-bg-light border">Tổng {formatDuration(totalMinutes(draft))} / tuần</span>
        {!barber.active && <span className="badge text-bg-warning">Thợ đang bị khoá: không nhận lịch hẹn mới</span>}
      </div>

      {formError && <div className="alert alert-danger">{formError}</div>}
      {success && <div className="alert alert-success">Đã lưu lịch làm.</div>}

      <div className="card shadow-sm border-0">
        <ul className="list-group list-group-flush">
          {DAYS.map((day) => {
            const shifts = draft.filter((s) => s.dayOfWeek === day.value)
            const canAdd = suggestShift(shifts, limits) !== null
            return (
              <li key={day.value} className="list-group-item py-3">
                <div className="row g-2 align-items-start">
                  <div className="col-12 col-md-2 d-flex d-md-block align-items-center justify-content-between">
                    <div className="fw-semibold pt-md-1">{day.label}</div>
                    {shifts.length === 0 && <span className="badge text-bg-light text-muted border">Nghỉ</span>}
                  </div>

                  <div className="col-12 col-md-7">
                    {shifts.map((s, i) => {
                      const e = errors[s.key] ?? {}
                      const label = `${day.label} ca ${i + 1}`
                      return (
                        <div key={s.key} className="d-flex flex-wrap align-items-start gap-2 mb-2">
                          <div style={{ width: 110 }}>
                            <TimeSelect
                              className="form-select-sm"
                              value={s.startTime}
                              options={hourOptions}
                              invalid={!!e.startTime}
                              aria-label={`Giờ bắt đầu ${label}`}
                              onChange={(ev) => updateShift(s.key, 'startTime', ev.target.value)}
                            />
                          </div>
                          <span className="pt-1 text-muted">–</span>
                          <div style={{ width: 110 }}>
                            <TimeSelect
                              className="form-select-sm"
                              value={s.endTime}
                              options={hourOptions}
                              invalid={!!e.endTime}
                              aria-label={`Giờ kết thúc ${label}`}
                              onChange={(ev) => updateShift(s.key, 'endTime', ev.target.value)}
                            />
                          </div>
                          <button
                            type="button"
                            className="btn btn-sm btn-outline-secondary"
                            aria-label={`Bỏ ${label}`}
                            title="Bỏ ca này"
                            onClick={() => removeShift(s.key)}
                          >
                            ✕
                          </button>
                          {(e.startTime || e.endTime) && (
                            <div className="w-100 small text-danger">{e.startTime ?? e.endTime}</div>
                          )}
                        </div>
                      )
                    })}
                  </div>

                  <div className="col-12 col-md-3 d-flex flex-wrap gap-2 justify-content-md-end">
                    <button
                      type="button"
                      className="btn btn-sm btn-outline-dark"
                      disabled={!canAdd}
                      title={canAdd ? undefined : 'Đã kín tới giờ đóng cửa'}
                      onClick={() => addShift(day.value)}
                    >
                      + Thêm ca
                    </button>
                    <button type="button" className="btn btn-sm btn-link text-decoration-none" onClick={() => openCopy(day.value)}>
                      Chép sang ngày khác
                    </button>
                  </div>
                </div>
              </li>
            )
          })}
        </ul>

        <div className="card-footer bg-white d-flex flex-wrap align-items-center justify-content-end gap-2 p-3">
          {dirty && <span className="text-muted small me-auto">Có thay đổi chưa lưu</span>}
          <button type="button" className="btn btn-outline-secondary" disabled={!dirty || saving} onClick={undo}>
            Hoàn tác
          </button>
          <button type="button" className="btn btn-dark" disabled={!dirty || saving} onClick={save}>
            {saving ? (
              <>
                <span className="spinner-border spinner-border-sm me-2" aria-hidden="true" />
                Đang lưu...
              </>
            ) : (
              'Lưu lịch làm'
            )}
          </button>
        </div>
      </div>

      <ConfirmDialog
        show={copyFrom !== null}
        title={`Chép lịch ${copyFromLabel}`}
        confirmText="Chép"
        cancelText="Thôi"
        confirmVariant="dark"
        onConfirm={confirmCopy}
        onCancel={() => setCopyFrom(null)}
      >
        <p className="mb-2">
          Các ca của <strong>{copyFromLabel}</strong> sẽ thay cho ca hiện có của những ngày được chọn
          {draft.every((s) => s.dayOfWeek !== copyFrom) && ' (các ngày đó sẽ thành ngày nghỉ)'}:
        </p>
        {DAYS.filter((d) => d.value !== copyFrom).map((d) => (
          <div key={d.value} className="form-check">
            <input
              id={`copy-day-${d.value}`}
              type="checkbox"
              className="form-check-input"
              checked={copyTargets.includes(d.value)}
              onChange={() => toggleTarget(d.value)}
            />
            <label htmlFor={`copy-day-${d.value}`} className="form-check-label">
              {d.label}
            </label>
          </div>
        ))}
        <p className="text-muted small mt-2 mb-0">Thay đổi chỉ được lưu khi bấm "Lưu lịch làm".</p>
      </ConfirmDialog>
    </>
  )
}

export default BarberSchedulePage
