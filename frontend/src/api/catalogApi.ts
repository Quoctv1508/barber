import type { SalonService } from '../types/service'
import { request } from './api'

// Khớp SalonServiceController.java: danh sách công khai, chỉ dịch vụ đang bật.
// Admin xem cả dịch vụ đã tắt qua serviceApi.ts (/api/admin/services).
export function getActiveServices(): Promise<SalonService[]> {
  return request<SalonService[]>('/services')
}
