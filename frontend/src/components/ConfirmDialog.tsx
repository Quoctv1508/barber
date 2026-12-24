import type { ReactNode } from 'react'
import { useEffect, useId, useRef } from 'react'
import { createPortal } from 'react-dom'

type ConfirmDialogProps = {
  show: boolean
  title: string
  children: ReactNode // nội dung câu hỏi
  confirmText?: string
  cancelText?: string
  confirmVariant?: 'danger' | 'dark' | 'primary'
  loading?: boolean // đang xử lý sau khi bấm xác nhận -> khoá nút, không cho đóng
  onConfirm: () => void
  onCancel: () => void
}

// ---------------------------------------------------------------------------
// Bảng xác nhận dùng giao diện modal của Bootstrap, điều khiển bằng React
// (dự án chỉ import CSS của Bootstrap, không dùng bootstrap.js).
// Dùng lại cho mọi chỗ cần hỏi "Bạn có chắc...?" (đăng xuất, huỷ lịch, xoá...).
// ---------------------------------------------------------------------------
function ConfirmDialog({
  show,
  title,
  children,
  confirmText = 'Xác nhận',
  cancelText = 'Huỷ',
  confirmVariant = 'danger',
  loading = false,
  onConfirm,
  onCancel,
}: ConfirmDialogProps) {
  const titleId = useId()
  const cancelRef = useRef<HTMLButtonElement>(null)

  useEffect(() => {
    if (!show) return
    // Focus sẵn vào nút Huỷ: lỡ bấm Enter cũng không thực hiện hành động
    cancelRef.current?.focus()
    // Khoá cuộn trang phía sau khi bảng đang mở (giống Bootstrap)
    document.body.classList.add('modal-open')

    function handleKeyDown(e: KeyboardEvent) {
      if (e.key === 'Escape' && !loading) onCancel()
    }
    document.addEventListener('keydown', handleKeyDown)
    return () => {
      document.body.classList.remove('modal-open')
      document.removeEventListener('keydown', handleKeyDown)
    }
  }, [show, loading, onCancel])

  if (!show) return null

  // createPortal: gắn thẳng vào <body> để không bị ảnh hưởng bởi CSS của chỗ gọi (vd navbar tối)
  return createPortal(
    <>
      <div
        className="modal fade show d-block"
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        tabIndex={-1}
        // Bấm ra vùng tối bên ngoài -> đóng
        onClick={(e) => {
          if (e.target === e.currentTarget && !loading) onCancel()
        }}
      >
        <div className="modal-dialog modal-dialog-centered">
          <div className="modal-content border-0 shadow">
            <div className="modal-header">
              <h2 className="modal-title h5" id={titleId}>
                {title}
              </h2>
              <button
                type="button"
                className="btn-close"
                aria-label="Đóng"
                onClick={onCancel}
                disabled={loading}
              />
            </div>
            <div className="modal-body">{children}</div>
            <div className="modal-footer">
              <button
                ref={cancelRef}
                type="button"
                className="btn btn-outline-secondary"
                onClick={onCancel}
                disabled={loading}
              >
                {cancelText}
              </button>
              <button
                type="button"
                className={`btn btn-${confirmVariant}`}
                onClick={onConfirm}
                disabled={loading}
              >
                {loading && (
                  <span className="spinner-border spinner-border-sm me-2" aria-hidden="true" />
                )}
                {confirmText}
              </button>
            </div>
          </div>
        </div>
      </div>
      <div className="modal-backdrop fade show" />
    </>,
    document.body,
  )
}

export default ConfirmDialog
