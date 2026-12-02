import type { Ingredient } from '@/api/catalog'
import type { BowlItem, Suggestion } from '@/api/bowls'

export const MAX_ITEMS = 20

/** Lý do không áp dụng được (dùng làm title cho nút), null = áp dụng được. */
export function blockReason(items: BowlItem[], s: Suggestion): string | null {
  if (s.ingredientId === null) return 'Nguyên liệu này chưa có trong danh mục'
  const has = items.some((i) => i.ingredientId === s.ingredientId)
  if (s.action === 'ADD') return has || items.length < MAX_ITEMS ? null : `Bát đã đầy (tối đa ${MAX_ITEMS} nguyên liệu)`
  return has ? null : 'Nguyên liệu này không có trong bát'
}

export const canApply = (items: BowlItem[], s: Suggestion) => blockReason(items, s) === null

export function applySuggestion(items: BowlItem[], s: Suggestion, ing?: Ingredient): BowlItem[] {
  if (!canApply(items, s)) return items
  if (s.action === 'REMOVE') return items.filter((i) => i.ingredientId !== s.ingredientId)
  const set = (i: BowlItem): BowlItem => ({ ...i, quantity: s.quantity ?? i.quantity, unit: s.unit ?? i.unit })
  if (items.some((i) => i.ingredientId === s.ingredientId)) {
    return items.map((i) => (i.ingredientId === s.ingredientId ? set(i) : i))
  }
  if (s.action !== 'ADD' || !ing) return items
  return [...items, set({ ingredientId: ing.id, name: ing.name, emoji: ing.emoji, group: ing.group, quantity: 1, unit: 'G' })]
}
