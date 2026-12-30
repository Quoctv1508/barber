import type { Role } from '../types/auth'

// ---------------------------------------------------------------------------
// Đường dẫn các trang, gom 1 chỗ để đổi URL không phải sửa nhiều file.
// Khu /admin/** chỉ ADMIN vào được (RoleRoute), khớp SecurityConfig: /api/users/** và /api/admin/** hasRole("ADMIN").
// ---------------------------------------------------------------------------
export const PATHS = {
  login: '/login',
  register: '/register',
  home: '/home', // trang của khách / thợ
  profile: '/profile', // hồ sơ của chính mình (mọi vai trò)
  adminDashboard: '/admin/dashboard',
  adminUsers: '/admin/users',
  adminUserEdit: (id: number) => `/admin/users/${id}/edit`,
  adminBarbers: '/admin/barbers',
  adminBarberNew: '/admin/barbers/new',
  adminBarberEdit: (id: number) => `/admin/barbers/${id}/edit`,
  adminBarberSchedule: (id: number) => `/admin/barbers/${id}/schedule`,
  adminServices: '/admin/services',
  adminServiceNew: '/admin/services/new',
  adminServiceEdit: (id: number) => `/admin/services/${id}/edit`,
} as const

// Trang đầu tiên sau khi đăng nhập, theo vai trò
export function homePathFor(role: Role): string {
  return role === 'ADMIN' ? PATHS.adminDashboard : PATHS.home
}

// Vai trò này có được vào đường dẫn này không (dùng khi quay lại trang cũ sau đăng nhập)
export function canAccess(role: Role, pathname: string): boolean {
  if (pathname === '/admin' || pathname.startsWith('/admin/')) return role === 'ADMIN'
  return true
}
