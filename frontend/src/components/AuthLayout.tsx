import type { ReactNode } from 'react'

type AuthLayoutProps = {
  title: string
  subtitle?: string
  children: ReactNode
}

// Khung card giữa màn hình, dùng chung cho Đăng ký / Đăng nhập / Quên mật khẩu
function AuthLayout({ title, subtitle, children }: AuthLayoutProps) {
  return (
    <div className="container min-vh-100 d-flex align-items-center justify-content-center py-5">
      <div className="card shadow-sm border-0" style={{ maxWidth: 460, width: '100%' }}>
        <div className="card-body p-4 p-md-5">
          <div className="text-center mb-4">
            <h1 className="h3 fw-bold mb-1">{title}</h1>
            {subtitle && <p className="text-muted mb-0">{subtitle}</p>}
          </div>
          {children}
        </div>
      </div>
    </div>
  )
}

export default AuthLayout
