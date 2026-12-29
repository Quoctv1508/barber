import type { SalonService } from '../types/service'

export type ServiceGroup = {
  key: string // dùng làm React key
  name: string
  services: SalonService[]
}

export const UNCATEGORIZED_NAME = 'Dịch vụ khác'

// Gom dịch vụ theo nhóm, giữ nguyên thứ tự server trả về (nhóm theo sort_order, trong nhóm theo tên).
// Dịch vụ không có nhóm gom vào "Dịch vụ khác", luôn đặt cuối.
export function groupByCategory(services: SalonService[]): ServiceGroup[] {
  const groups = new Map<string, ServiceGroup>()
  let uncategorized: ServiceGroup | null = null

  for (const s of services) {
    if (s.categoryId === null) {
      uncategorized ??= { key: 'none', name: UNCATEGORIZED_NAME, services: [] }
      uncategorized.services.push(s)
      continue
    }
    const key = String(s.categoryId)
    let group = groups.get(key)
    if (!group) {
      group = { key, name: s.categoryName ?? UNCATEGORIZED_NAME, services: [] }
      groups.set(key, group)
    }
    group.services.push(s)
  }

  const result = [...groups.values()]
  if (uncategorized) result.push(uncategorized)
  return result
}
