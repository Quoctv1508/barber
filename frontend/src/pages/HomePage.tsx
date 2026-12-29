// Trang chính của khách / thợ: bảng dịch vụ đang bật (GET /api/services), gom theo nhóm.
// Chỉ để xem giá và thời lượng; nút đặt lịch thêm khi làm chức năng đặt lịch.

import { useEffect, useState } from 'react'
import { getErrorMessage } from '../api/api'
import { getActiveServices } from '../api/catalogApi'
import { useAuth } from '../auth/authContext'
import type { SalonService } from '../types/service'
import { groupByCategory } from '../utils/catalog'
import { formatDuration, formatVnd } from '../utils/format'

// Kết quả tải gần nhất, gắn với lần tải (bấm "Thử lại" thì tăng attempt)
type LoadResult = {
  attempt: number
  services: SalonService[] | null
  error: string
}

function HomePage() {
  const { user } = useAuth()
  const [attempt, setAttempt] = useState(0)
  const [result, setResult] = useState<LoadResult | null>(null)

  useEffect(() => {
    let ignore = false

    getActiveServices()
      .then((services) => {
        if (!ignore) setResult({ attempt, services, error: '' })
      })
      .catch((err) => {
        if (!ignore) setResult({ attempt, services: null, error: getErrorMessage(err) })
      })

    return () => {
      ignore = true
    }
  }, [attempt])

  // Suy ra từ state thay vì setLoading trong effect
  const loading = result?.attempt !== attempt
  const error = !loading && result ? result.error : ''
  const services = !loading && result ? result.services : null
  const groups = services ? groupByCategory(services) : []

  return (
    <>
      <div className="mb-4">
        <h1 className="h3 fw-bold mb-1">Xin chào, {user?.fullName}</h1>
        <p className="text-muted mb-0">Bảng giá dịch vụ của tiệm</p>
      </div>

      <div className="alert alert-light border small mb-4">
        {user?.role === 'BARBER'
          ? 'Lịch làm việc của bạn sẽ có ở đây trong bản cập nhật sau.'
          : 'Đặt lịch online đang được xây dựng. Hiện bạn có thể xem dịch vụ, giá và thời lượng.'}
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

      {services && groups.length === 0 && (
        <div className="text-center text-muted py-5">Tiệm chưa có dịch vụ nào. Vui lòng quay lại sau.</div>
      )}

      {groups.map((group) => (
        <section key={group.key} className="mb-5" aria-labelledby={`group-${group.key}`}>
          <h2 id={`group-${group.key}`} className="h5 fw-bold mb-3">
            {group.name}
          </h2>
          <div className="row g-3">
            {group.services.map((s) => (
              <div key={s.id} className="col-12 col-sm-6 col-lg-4">
                <ServiceCard service={s} />
              </div>
            ))}
          </div>
        </section>
      ))}
    </>
  )
}

function ServiceCard({ service }: { service: SalonService }) {
  // Link ảnh hỏng -> hiện ô thay thế, không để biểu tượng ảnh vỡ
  const [imageFailed, setImageFailed] = useState(false)
  const showImage = service.imageUrl && !imageFailed

  return (
    <div className="card h-100 border-0 shadow-sm overflow-hidden">
      {showImage ? (
        <img
          src={service.imageUrl ?? undefined}
          alt={service.name}
          className="card-img-top service-card__image"
          loading="lazy"
          onError={() => setImageFailed(true)}
        />
      ) : (
        <div className="service-card__placeholder" aria-hidden="true">
          ✂
        </div>
      )}
      <div className="card-body d-flex flex-column">
        <h3 className="h6 fw-bold mb-1">{service.name}</h3>
        {service.description && (
          <p className="text-muted small mb-3 service-card__description">{service.description}</p>
        )}
        <div className="d-flex justify-content-between align-items-end mt-auto">
          <span className="fw-bold fs-5">{formatVnd(service.price)}</span>
          <span className="badge text-bg-light border">{formatDuration(service.durationMinutes)}</span>
        </div>
      </div>
    </div>
  )
}

export default HomePage
