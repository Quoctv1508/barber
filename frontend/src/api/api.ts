// ---------------------------------------------------------------------------
// Hàm gọi API dùng chung cho cả ứng dụng. Mọi file trong api/ đều gọi qua `request`.
// - Access token giữ trong bộ nhớ (biến), refresh token nằm trong cookie HttpOnly.
// - Gặp 401 thì tự gọi /auth/refresh một lần rồi thử lại request.
// ---------------------------------------------------------------------------

import type { LoginResponse } from "../types/auth";

// Lỗi theo từng ô từ backend, vd: { phone: "Số điện thoại đã tồn tại" }
export type FieldErrors = Record<string, string>;

export class ApiError extends Error {
  readonly status: number;
  readonly fieldErrors: FieldErrors;

  constructor(status: number, message: string, fieldErrors: FieldErrors = {}) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

// Dev: '/api' (Vite proxy chuyển sang localhost:8080).
// Deploy: đặt VITE_API_URL trong file .env, vd https://api.barber.vn/api
const BASE_URL = import.meta.env.VITE_API_URL ?? "/api";

// ---------------------------------------------------------------------------
// Access token (chỉ nằm trong bộ nhớ, F5 sẽ mất -> gọi restoreSession khi app khởi động)
// ---------------------------------------------------------------------------
let accessToken: string | null = null;

export const setAccessToken = (t: string | null) => {
  accessToken = t;
};

// Xoá phiên phía frontend (khi đăng xuất)
export const clearSession = () => {
  accessToken = null;
};

// AuthProvider đăng ký hàm này để biết khi phiên hết hạn giữa chừng (refresh thất bại)
// -> xoá user trong state -> ProtectedRoute tự chuyển về /login.
let onSessionExpired: (() => void) | null = null;
export const setOnSessionExpired = (fn: (() => void) | null) => {
  onSessionExpired = fn;
};

// Dùng chung 1 lần refresh khi nhiều request cùng bị 401.
// Quan trọng: refresh token bị xoay vòng mỗi lần gọi, 2 lần refresh song song sẽ đá nhau.
let refreshing: Promise<LoginResponse | null> | null = null;

async function tryRefresh(): Promise<LoginResponse | null> {
  try {
    const res = await fetch(`${BASE_URL}/auth/refresh`, {
      method: "POST",
      credentials: "include", // gửi cookie refresh_token
    });
    if (!res.ok) return null;
    const data = (await res.json()) as LoginResponse;
    accessToken = data.accessToken;
    return data;
  } catch {
    return null;
  }
}

function refreshOnce(): Promise<LoginResponse | null> {
  refreshing ??= tryRefresh().finally(() => {
    refreshing = null;
  });
  return refreshing;
}

// Gọi 1 lần khi app khởi động (AuthProvider) để lấy lại phiên sau F5.
// Trả về LoginResponse (có user) nếu còn đăng nhập, null nếu không.
export function restoreSession(): Promise<LoginResponse | null> {
  return refreshOnce();
}

// ---------------------------------------------------------------------------
// request
// ---------------------------------------------------------------------------
// path: phần sau /api, vd '/auth/register'
export async function request<T>(
  path: string,
  init: RequestInit = {},
  retry = true,
): Promise<T> {
  const headers = new Headers(init.headers);
  if (init.body && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }
  if (accessToken) headers.set("Authorization", `Bearer ${accessToken}`);

  let res: Response;
  try {
    res = await fetch(`${BASE_URL}${path}`, {
      ...init,
      headers,
      credentials: "include", // để nhận/gửi cookie refresh_token
    });
  } catch {
    // fetch chỉ ném lỗi khi KHÔNG kết nối được (server tắt, mất mạng...)
    throw new ApiError(0, "Không kết nối được tới server");
  }

  // Access token hết hạn -> refresh 1 lần rồi thử lại.
  // Bỏ qua /auth/* để login sai mật khẩu không bị coi là hết hạn.
  if (res.status === 401 && retry && !path.startsWith("/auth/")) {
    if (await refreshOnce()) {
      return request<T>(path, init, false);
    }
    accessToken = null; // refresh cũng hỏng -> coi như đã đăng xuất
    onSessionExpired?.();
  }

  // 204 No Content hoặc body không phải JSON -> null
  const body = await res.json().catch(() => null);

  if (!res.ok) {
    const message = body?.message ?? `Có lỗi xảy ra (HTTP ${res.status})`;
    // Khớp ErrorResponse.java: { status, message, fieldErrors?, timestamp }
    throw new ApiError(res.status, message, body?.fieldErrors ?? {});
  }

  return body as T;
}

// Lấy câu thông báo lỗi để hiện cho người dùng, dù lỗi thuộc loại gì
export function getErrorMessage(error: unknown): string {
  if (error instanceof ApiError) return error.message;
  return "Đã xảy ra lỗi, vui lòng thử lại";
}