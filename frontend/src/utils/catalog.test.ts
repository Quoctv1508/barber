import { describe, expect, it } from 'vitest'
import type { SalonService } from '../types/service'
import { groupByCategory, UNCATEGORIZED_NAME } from './catalog'

function svc(id: number, categoryId: number | null, categoryName: string | null): SalonService {
  return {
    id,
    categoryId,
    categoryName,
    name: `Dịch vụ ${id}`,
    description: null,
    price: 100000,
    durationMinutes: 30,
    imageUrl: null,
  }
}

describe('groupByCategory', () => {
  it('gom theo nhóm, giữ thứ tự nhóm và thứ tự dịch vụ server trả về', () => {
    const groups = groupByCategory([
      svc(1, 2, 'Cắt tóc'),
      svc(2, 2, 'Cắt tóc'),
      svc(3, 1, 'Hoá chất'),
    ])

    expect(groups.map((g) => g.name)).toEqual(['Cắt tóc', 'Hoá chất'])
    expect(groups[0].services.map((s) => s.id)).toEqual([1, 2])
    expect(groups[1].services.map((s) => s.id)).toEqual([3])
  })

  it('dịch vụ không có nhóm gom vào "Dịch vụ khác" và luôn nằm cuối', () => {
    const groups = groupByCategory([svc(1, null, null), svc(2, 1, 'Cắt tóc'), svc(3, null, null)])

    expect(groups.map((g) => g.name)).toEqual(['Cắt tóc', UNCATEGORIZED_NAME])
    expect(groups[1].services.map((s) => s.id)).toEqual([1, 3])
  })

  it('danh sách rỗng trả mảng rỗng', () => {
    expect(groupByCategory([])).toEqual([])
  })
})
