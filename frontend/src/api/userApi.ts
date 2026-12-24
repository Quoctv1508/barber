import type { PageResponse } from '../pages/page';
import type { UserResponse, UserUpdateRequest } from '../types/auth';
import { request } from './api';

// Khớp @RequestMapping("/api/users") trong UserController.java
const USERS = '/users';

export function getUsers(page: number, size: number): Promise<PageResponse<UserResponse>> {
  return request<PageResponse<UserResponse>>(`${USERS}?page=${page}&size=${size}`);
}

export function getUserById(id: number): Promise<UserResponse> {
  return request<UserResponse>(`${USERS}/${id}`);
}

export function updateUser(id: number, data: UserUpdateRequest): Promise<UserResponse> {
  return request<UserResponse>(`${USERS}/${id}`, {
    method: 'PUT',
    body: JSON.stringify(data),
  });
}
