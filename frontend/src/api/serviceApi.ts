import type { PageResponse } from '../types/page';
import type {
  AdminService,
  ServiceActiveRequest,
  ServiceCategory,
  ServiceRequest,
} from '../types/service';
import { request } from './api';

// Khớp AdminServiceController.java và AdminServiceCategoryController.java (chỉ ADMIN).
// Danh sách công khai cho khách là GET /api/services, không dùng ở đây.
const SERVICES = '/admin/services';
const CATEGORIES = '/admin/service-categories';

export function getServices(page: number, size: number): Promise<PageResponse<AdminService>> {
  return request<PageResponse<AdminService>>(`${SERVICES}?page=${page}&size=${size}`);
}

export function getServiceById(id: number): Promise<AdminService> {
  return request<AdminService>(`${SERVICES}/${id}`);
}

export function createService(data: ServiceRequest): Promise<AdminService> {
  return request<AdminService>(SERVICES, {
    method: 'POST',
    body: JSON.stringify(data),
  });
}

export function updateService(id: number, data: ServiceRequest): Promise<AdminService> {
  return request<AdminService>(`${SERVICES}/${id}`, {
    method: 'PUT',
    body: JSON.stringify(data),
  });
}

// Tắt (active=false) hoặc bật lại (active=true) dịch vụ
export function setServiceActive(id: number, active: boolean): Promise<AdminService> {
  const body: ServiceActiveRequest = { active };
  return request<AdminService>(`${SERVICES}/${id}/active`, {
    method: 'PATCH',
    body: JSON.stringify(body),
  });
}

export function getServiceCategories(): Promise<ServiceCategory[]> {
  return request<ServiceCategory[]>(CATEGORIES);
}
