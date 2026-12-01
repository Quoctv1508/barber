import type { ReactNode } from 'react'

type SubmitButtonProps = {
  loading: boolean
  loadingText?: string
  children: ReactNode // nội dung đặt giữa <SubmitButton>...</SubmitButton>
}

// Nút submit có spinner, tự disabled khi đang gửi (tránh bấm nhiều lần)
function SubmitButton({ loading, loadingText = 'Đang xử lý...', children }: SubmitButtonProps) {
  return (
    <button type="submit" className="btn btn-dark w-100 py-2" disabled={loading}>
      {loading ? (
        <>
          <span className="spinner-border spinner-border-sm me-2" aria-hidden="true" />
          {loadingText}
        </>
      ) : (
        children
      )}
    </button>
  )
}

export default SubmitButton
