// Kiểu dữ liệu cho màn hình admin quản lý thợ (/api/admin/barbers).

// Dữ liệu server trả về, khớp với AdminBarberResponse.java.
// Java trả null khi trống -> kiểu là string | null.
export type AdminBarber = {
  id: number // id dòng barbers (dùng trong URL /api/admin/barbers/{id})
  userId: number // id tài khoản users của thợ
  fullName: string
  phone: string
  email: string | null
  avatarUrl: string | null
  branchId: number
  branchName: string
  bio: string | null
  experienceYears: number
  ratingAvg: number // BigDecimal(3,2) trả về dạng số, vd 4.5
  ratingCount: number
  active: boolean
  createdAt: string // "YYYY-MM-DDTHH:mm:ss" giờ VN
}

// Body POST /api/admin/barbers, khớp với BarberCreateRequest.java.
// Không có branchId/ratingAvg/ratingCount: server tự gán.
export type BarberCreateRequest = {
  fullName: string
  phone: string
  email?: string | null
  password: string
  avatarUrl?: string | null
  bio?: string | null
  experienceYears: number // 0..60
}

// Body PUT /api/admin/barbers/{id}, khớp với BarberUpdateRequest.java.
// Không đổi SĐT, mật khẩu, chi nhánh, trạng thái khoá qua API này.
// email/avatarUrl/bio gửi null hoặc chuỗi rỗng -> server lưu null.
export type BarberUpdateRequest = {
  fullName: string
  email?: string | null
  avatarUrl?: string | null
  bio?: string | null
  experienceYears: number // 0..60
}

// Body PATCH /api/admin/barbers/{id}/active, khớp với BarberActiveRequest.java
export type BarberActiveRequest = {
  active: boolean // false = khoá, true = mở khoá
}

// Dữ liệu trên form tạo / sửa thợ (chỉ dùng ở frontend): ô trống là '',
// experienceYears giữ dạng chuỗi như trong ô input, khi gửi mới đổi sang số.
// phone/password chỉ dùng khi tạo (sửa thì không gửi).
export type BarberForm = {
  fullName: string
  phone: string
  email: string
  password: string
  avatarUrl: string
  bio: string
  experienceYears: string
}
