import type { PageResponse } from '../pages/page';
import type { UserResponse } from '../types/auth';
import { request } from './api';

// Dùng /auth vì SecurityConfig đang permitAll("/api/auth/**").
// Nếu để /users/register thì Spring Security sẽ chặn (chưa đăng nhập).
const USERS = "/user";

export function getUsers(page: number, size: number): Promise<PageResponse<UserResponse>> {
  return request<PageResponse<UserResponse>>(`${USERS}?page=${page}&size=${size}`);
}

// Sau này thêm:
// export function login(data: LoginRequest) { return request<LoginResponse>(`${AUTH}/login`, {...}) }
