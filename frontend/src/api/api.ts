// ---------------------------------------------------------------------------
// Hàm gọi API dùng chung cho cả ứng dụng. Mọi file trong api/ đều gọi qua `request`.
// Muốn thêm JWT, đổi URL server, xử lý lỗi chung... -> chỉ sửa ở file này.
// ---------------------------------------------------------------------------

// Lỗi theo từng ô từ backend, vd: { phone: "Số điện thoại đã tồn tại" }
export type FieldErrors = Record<string, string>

export class ApiError extends Error {
  readonly status: number
  readonly fieldErrors: FieldErrors

  constructor(status: number, message: string, fieldErrors: FieldErrors = {}) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

// Dev: '/api' (Vite proxy chuyển sang localhost:8080).
// Deploy: đặt VITE_API_URL trong file .env, vd https://api.barber.vn/api
const BASE_URL = import.meta.env.VITE_API_URL ?? '/api'

// Key lưu JWT. Làm đăng nhập xong thì localStorage.setItem(TOKEN_KEY, token)
export const TOKEN_KEY = 'access_token'

// path: phần sau /api, vd '/auth/register'
export async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  // new Headers(...) nhận mọi dạng headers (object, mảng, Headers) -> gộp an toàn
  const headers = new Headers(init.headers)
  if (init.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  // Có token thì tự gắn -> API cần đăng nhập không phải tự làm
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }

  let res: Response
  try {
    res = await fetch(`${BASE_URL}${path}`, { ...init, headers })
  } catch {
    // fetch chỉ ném lỗi khi KHÔNG kết nối được (server tắt, mất mạng...)
    throw new ApiError(0, 'Không kết nối được tới server')
  }

  // 204 No Content hoặc body không phải JSON -> null
  const body = await res.json().catch(() => null)

  if (!res.ok) {
    // 401 = token hết hạn / sai -> xoá token.
    // Việc chuyển sang trang /login để react-router lo (khi bạn thêm router),
    // không dùng window.location vì app này là SPA, không có file login.html.
    if (res.status === 401) {
      localStorage.removeItem(TOKEN_KEY)
    }
    const message = body?.message ?? `Có lỗi xảy ra (HTTP ${res.status})`
    throw new ApiError(res.status, message, body?.errors ?? {})
  }

  return body as T
}

// Lấy câu thông báo lỗi để hiện cho người dùng, dù lỗi thuộc loại gì
export function getErrorMessage(error: unknown): string {
  if (error instanceof ApiError) return error.message
  return 'Đã xảy ra lỗi, vui lòng thử lại'
}
