// Kết quả phân trang, khớp với PageResponse.java
export type PageResponse<T> = {
  content: T[]
  page: number // bắt đầu từ 0
  size: number
  totalElements: number
  totalPages: number
}
