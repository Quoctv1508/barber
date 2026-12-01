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
