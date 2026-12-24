// Khớp với enum Role.java
export type Role = 'CUSTOMER' | 'BARBER' | 'ADMIN'

// Dữ liệu trên form đăng ký (có confirmPassword, chỉ dùng ở frontend)
export type RegisterForm = {
  fullName: string
  phone: string
  email: string
  password: string
  confirmPassword: string
}

// Body gửi lên server, khớp với RegisterRequest.java (không có confirmPassword).
// `email?` -> dấu ? nghĩa là có thể không gửi (undefined).
export type UserCreateRequest = {
  fullName: string
  phone: string
  email?: string
  password: string
}

// Body PUT /api/users/{id}, khớp với UserUpdateRequest.java.
// Không có phone/role/password: các field này không sửa qua API này.
// email/avatarUrl gửi null hoặc chuỗi rỗng -> server lưu null.
export type UserUpdateRequest = {
  fullName: string
  email?: string | null
  avatarUrl?: string | null
}

// Dữ liệu trên form sửa user (chỉ dùng ở frontend): ô trống là '',
// khi gửi sẽ đổi sang UserUpdateRequest (chuỗi rỗng -> null).
export type UserUpdateForm = {
  fullName: string
  email: string
  avatarUrl: string
}

// Dữ liệu server trả về (khớp với UserResponse.java bạn sẽ tạo).
// Java trả null khi email trống -> kiểu là string | null chứ không phải email?
export type UserResponse = {
  id: number;
  fullName: string;
  phone: string;
  email: string | null;
  role: Role;
  avatarUrl: string | null;
  active: boolean;
  createdAt: string; 
  updatedAt: string;
};

// Dữ liệu trên form đăng nhập (chỉ dùng ở frontend)
export type LoginForm = {
  phone: string
  password: string
}

// Body POST /api/auth/login, khớp với LoginRequest.java
export type LoginRequest = {
  phone: string
  password: string
}

// Response của POST /api/auth/login và /api/auth/refresh, khớp với LoginResponse.java.
// Refresh token KHÔNG có ở đây: server đặt trong cookie HttpOnly "refresh_token"
// -> gọi /refresh phải gửi kèm cookie (fetch: credentials: 'include').
export type LoginResponse = {
  accessToken: string
  tokenType: 'Bearer'
  expiresAt: string // "YYYY-MM-DDTHH:mm:ss" giờ VN, hạn access token (15 phút)
  user: UserResponse
}
