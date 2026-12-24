// Kiểu lỗi DÙNG CHUNG cho mọi form (đăng ký, đăng nhập, đặt lịch...).
// FormErrors<LoginForm> -> { phone?: string; password?: string }
export type FormErrors<T> = Partial<Record<keyof T, string>>
