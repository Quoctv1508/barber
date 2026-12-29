// Kiểu dữ liệu cho dịch vụ: danh sách công khai (/api/services) và admin quản lý (/api/admin/services).

// Dịch vụ đang bật cho khách xem, khớp với SalonServiceResponse.java (GET /api/services).
// Server đã sắp theo thứ tự nhóm rồi đến tên, dịch vụ không có nhóm nằm cuối.
export type SalonService = {
  id: number
  categoryId: number | null
  categoryName: string | null
  name: string
  description: string | null
  price: number // VND, số nguyên
  durationMinutes: number
  imageUrl: string | null
}

// Dữ liệu server trả về, khớp với AdminServiceResponse.java.
// Java trả null khi trống -> kiểu là ... | null.
export type AdminService = {
  id: number
  categoryId: number | null // null = không thuộc nhóm nào
  categoryName: string | null
  name: string
  description: string | null
  price: number // VND, số nguyên (DECIMAL(12,0) trả về dạng số)
  durationMinutes: number
  imageUrl: string | null
  active: boolean
  createdAt: string // "YYYY-MM-DDTHH:mm:ss" giờ VN
}

// Body POST và PUT /api/admin/services, khớp với ServiceRequest.java (thêm và sửa dùng chung).
// Không có active: bật/tắt qua PATCH /{id}/active.
export type ServiceRequest = {
  categoryId: number | null
  name: string
  description?: string | null
  price: number // số nguyên ≥ 0, tối đa 12 chữ số
  durationMinutes: number // 1..480
  imageUrl?: string | null
}

// Body PATCH /api/admin/services/{id}/active, khớp với ServiceActiveRequest.java
export type ServiceActiveRequest = {
  active: boolean // false = tắt, true = bật lại
}

// Dữ liệu trên form thêm / sửa dịch vụ (chỉ dùng ở frontend): giá trị giữ dạng chuỗi như trong ô nhập,
// khi gửi mới đổi sang ServiceRequest. categoryId '' = không có nhóm.
export type ServiceForm = {
  categoryId: string
  name: string
  description: string
  price: string
  durationMinutes: string
  imageUrl: string
}

// Nhóm dịch vụ, khớp với ServiceCategoryResponse.java
export type ServiceCategory = {
  id: number
  name: string
  sortOrder: number
}
