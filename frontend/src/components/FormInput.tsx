import type { InputHTMLAttributes, ReactNode } from 'react'

// ---------------------------------------------------------------------------
// Props = "tham số" truyền vào component, giống tham số của hàm.
// InputHTMLAttributes<HTMLInputElement>: nhận được MỌI thuộc tính của <input>
// (type, placeholder, maxLength, value, onChange...) mà không cần khai báo lại.
// Thêm vài props riêng: label, error, hint, append.
// ---------------------------------------------------------------------------
type FormInputProps = InputHTMLAttributes<HTMLInputElement> & {
  name: string
  label: string
  error?: string
  hint?: ReactNode // chữ nhỏ cạnh label, vd "(không bắt buộc)"
  append?: ReactNode // phần tử gắn bên phải ô input, vd nút con mắt
}

function FormInput({
  name,
  label,
  error,
  hint,
  append,
  required,
  id = name, // không truyền id thì dùng luôn name
  className = '',
  ...inputProps // "rest": các props còn lại -> đổ thẳng vào <input>
}: FormInputProps) {
  const input = (
    <input
      id={id}
      name={name}
      className={`form-control ${error ? 'is-invalid' : ''} ${className}`}
      aria-invalid={!!error}
      {...inputProps}
    />
  )
  const feedback = <div className="invalid-feedback">{error}</div>

  return (
    <div className="mb-3">
      <label htmlFor={id} className="form-label">
        {label} {required && <span className="text-danger">*</span>}
        {hint && <span className="text-muted small"> {hint}</span>}
      </label>

      {/* Có append -> bọc trong input-group của Bootstrap */}
      {append ? (
        <div className="input-group has-validation">
          {input}
          {append}
          {feedback}
        </div>
      ) : (
        <>
          {input}
          {feedback}
        </>
      )}
    </div>
  )
}

export default FormInput
