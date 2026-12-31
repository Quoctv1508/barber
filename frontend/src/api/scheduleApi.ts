import type { TimeOff, TimeOffRequest, WorkingHoursRequest, WorkingHoursResponse } from '../types/schedule'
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

const timeOffUrl = (barberId: number) => `/admin/barbers/${barberId}/time-off`

// Các khoảng nghỉ chưa kết thúc, sắp theo thời gian bắt đầu
export function getTimeOff(barberId: number): Promise<TimeOff[]> {
  return request<TimeOff[]>(timeOffUrl(barberId))
}

export function createTimeOff(barberId: number, data: TimeOffRequest): Promise<TimeOff> {
  return request<TimeOff>(timeOffUrl(barberId), {
    method: 'POST',
    body: JSON.stringify(data),
  })
}

// Xoá hẳn (time_off không gắn với lịch sử lịch hẹn). Server trả 204.
export function deleteTimeOff(barberId: number, timeOffId: number): Promise<void> {
  return request<void>(`${timeOffUrl(barberId)}/${timeOffId}`, { method: 'DELETE' })
}
