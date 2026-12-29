import type { PageResponse } from '../types/page';
import type {
  AdminBarber,
  BarberActiveRequest,
  BarberCreateRequest,
  BarberUpdateRequest,
} from '../types/barber';
import { request } from './api';

// Khớp @RequestMapping("/api/admin/barbers") trong AdminBarberController.java (chỉ ADMIN)
const BARBERS = '/admin/barbers';

export function getBarbers(page: number, size: number): Promise<PageResponse<AdminBarber>> {
  return request<PageResponse<AdminBarber>>(`${BARBERS}?page=${page}&size=${size}`);
}

export function getBarberById(id: number): Promise<AdminBarber> {
  return request<AdminBarber>(`${BARBERS}/${id}`);
}

export function createBarber(data: BarberCreateRequest): Promise<AdminBarber> {
  return request<AdminBarber>(BARBERS, {
    method: 'POST',
    body: JSON.stringify(data),
  });
}

export function updateBarber(id: number, data: BarberUpdateRequest): Promise<AdminBarber> {
  return request<AdminBarber>(`${BARBERS}/${id}`, {
    method: 'PUT',
    body: JSON.stringify(data),
  });
}

// Khoá (active=false) hoặc mở khoá (active=true) thợ
export function setBarberActive(id: number, active: boolean): Promise<AdminBarber> {
  const body: BarberActiveRequest = { active };
  return request<AdminBarber>(`${BARBERS}/${id}/active`, {
    method: 'PATCH',
    body: JSON.stringify(body),
  });
}
