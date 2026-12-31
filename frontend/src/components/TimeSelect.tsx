import type { SelectHTMLAttributes } from 'react'

type TimeSelectProps = Omit<SelectHTMLAttributes<HTMLSelectElement>, 'value' | 'children'> & {
  value: string // "HH:mm", '' khi chưa chọn
  options: string[] // các mốc giờ được chọn, vd timeOptions('08:00', '21:00', 15)
  invalid?: boolean
  placeholder?: string // hiện khi chưa chọn; không truyền thì không có dòng trống
}

// ---------------------------------------------------------------------------
// Ô chọn giờ dạng danh sách, chỉ có các mốc theo bước slot (08:00, 08:15...).
// Thay cho <input type="time">: bảng chọn của trình duyệt vẫn cho chọn phút lẻ (step chỉ để kiểm tra)
// và hiện kiểu 12 giờ SA/CH tuỳ máy. Ở đây luôn là 24 giờ "HH:mm".
// ---------------------------------------------------------------------------
function TimeSelect({ value, options, invalid = false, placeholder, className = '', ...selectProps }: TimeSelectProps) {
  // Giá trị cũ không nằm trong danh sách (vd dữ liệu nhập trước khi có luật) -> vẫn hiện để người dùng thấy và sửa
  const extra = value !== '' && !options.includes(value) ? value : null

  return (
    <select
      value={value}
      className={`form-select ${invalid ? 'is-invalid' : ''} ${className}`}
      aria-invalid={invalid}
      {...selectProps}
    >
      {placeholder !== undefined && (
        <option value="" disabled>
          {placeholder}
        </option>
      )}
      {extra && <option value={extra}>{extra} (không hợp lệ)</option>}
      {options.map((t) => (
        <option key={t} value={t}>
          {t}
        </option>
      ))}
    </select>
  )
}

export default TimeSelect
