import type { WorkingHoursRequest, WorkingHoursResponse } from '../types/schedule'
import { request } from './api'

// Khớp AdminBarberScheduleController.java (chỉ ADMIN)
const workingHoursUrl = (barberId: number) => `/admin/barbers/${barberId}/working-hours`

export function getWorkingHours(barberId: number): Promise<WorkingHoursResponse> {
  return request<WorkingHoursResponse>(workingHoursUrl(barberId))
}

// Lưu cả tuần: server thay toàn bộ ca cũ bằng danh sách này
export function replaceWorkingHours(barberId: number, data: WorkingHoursRequest): Promise<WorkingHoursResponse> {
  return request<WorkingHoursResponse>(workingHoursUrl(barberId), {
    method: 'PUT',
    body: JSON.stringify(data),
  })
}
