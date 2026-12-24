// Spinner giữa màn hình, dùng khi đang kiểm tra phiên đăng nhập
function PageSpinner() {
  return (
    <div className="min-vh-100 d-flex align-items-center justify-content-center">
      <div className="spinner-border text-secondary" role="status">
        <span className="visually-hidden">Đang tải...</span>
      </div>
    </div>
  )
}

export default PageSpinner
