import { useState } from 'react'
import type { ChangeEvent } from 'react'
import type { FormErrors } from '../types/form'

// ---------------------------------------------------------------------------
// Custom hook DÙNG CHUNG cho mọi form.
// Custom hook = hàm tên bắt đầu bằng "use", bên trong dùng hook khác (useState...).
// Nó gom phần logic lặp lại (state, onChange, lỗi) để component chỉ lo giao diện.
// Giống tách Service ra khỏi Controller bên Spring.
//
// <T extends object>: generic — T là kiểu của form (RegisterForm, LoginForm...)
// ---------------------------------------------------------------------------
export function useForm<T extends object>(
  initialValues: T,
  validate: (values: T) => FormErrors<T>,
) {
  const [values, setValues] = useState<T>(initialValues)
  const [errors, setErrors] = useState<FormErrors<T>>({})

  // Dùng được cho <input>, <textarea> và <select>
  function handleChange(e: ChangeEvent<HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement>) {
    const { name, value } = e.target
    // setX(prev => ...) luôn lấy state MỚI NHẤT -> an toàn hơn setX({ ...values })
    setValues((prev) => ({ ...prev, [name]: value }))
    // Đang sửa ô nào thì xoá lỗi ô đó
    setErrors((prev) => ({ ...prev, [name]: undefined }))
  }

  // Đổi 1 ô từ code (không qua sự kiện nhập), vd tự điền ngày kết thúc theo ngày bắt đầu
  function setField<K extends keyof T>(name: K, value: T[K]) {
    setValues((prev) => ({ ...prev, [name]: value }))
    setErrors((prev) => ({ ...prev, [name]: undefined }))
  }

  // Validate toàn bộ form, trả về true nếu hợp lệ
  function validateAll(): boolean {
    const result = validate(values)
    setErrors(result)
    return Object.keys(result).length === 0
  }

  function reset() {
    setValues(initialValues)
    setErrors({})
  }

  return { values, errors, setErrors, handleChange, setField, validateAll, reset }
}
