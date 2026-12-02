import { describe, expect, it } from 'vitest'
import type { BowlItem, Suggestion } from '@/api/bowls'
import type { Ingredient } from '@/api/catalog'
import { applySuggestion, canApply, MAX_ITEMS } from '../applySuggestion'

const item = (id: number, quantity = 100): BowlItem =>
  ({ ingredientId: id, name: `I${id}`, emoji: null, group: 'OTHER', quantity, unit: 'G' })
const items = [item(1), item(2)]
const s: Suggestion = { action: 'ADD', ingredient: 'Muối', ingredientId: 9, emoji: '🧂', quantity: 2, unit: 'G', reason: '' }
const salt: Ingredient = { id: 9, name: 'Muối', slug: 'muoi', group: 'SPICE', emoji: '🧂', status: 'APPROVED' }

describe('applySuggestion', () => {
  it('ADD appends new ingredient', () => {
    expect(applySuggestion(items, s, salt)).toEqual([...items,
      { ingredientId: 9, name: 'Muối', emoji: '🧂', group: 'SPICE', quantity: 2, unit: 'G' }])
  })

  it('ADD on existing sets quantity', () => {
    expect(applySuggestion(items, { ...s, ingredientId: 2, quantity: 50 })[1]!.quantity).toBe(50)
  })

  it('REMOVE drops item', () => {
    expect(applySuggestion(items, { ...s, action: 'REMOVE', ingredientId: 1 })).toEqual([item(2)])
  })

  it('ADJUST sets quantity and unit', () => {
    expect(applySuggestion(items, { ...s, action: 'ADJUST', ingredientId: 1, quantity: 1.5, unit: 'TBSP' })[0])
      .toMatchObject({ quantity: 1.5, unit: 'TBSP' })
  })

  it('cannot apply unmatched suggestion', () => {
    expect(canApply(items, { ...s, ingredientId: null })).toBe(false)
    expect(canApply(items, { ...s, action: 'ADJUST', ingredientId: 5 })).toBe(false)
  })

  it('cannot ADD when bowl is full', () => {
    const full = Array.from({ length: MAX_ITEMS }, (_, i) => item(i + 100))
    expect(canApply(full, s)).toBe(false)
    expect(applySuggestion(full, s, salt)).toBe(full)
  })
})
