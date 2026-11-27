import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import type { AiReview, Suggestion } from '@/api/bowls'
import ReviewPanel from '../ReviewPanel.vue'

const s = (ingredientId: number | null): Suggestion =>
  ({ action: 'ADD', ingredient: ingredientId ? 'Muối' : 'Nấm truffle', ingredientId, emoji: null, quantity: 2, unit: 'G', reason: 'r' })
const review: AiReview = {
  id: 1, status: 'SUCCESS', score: 72, summary: 'Ổn', issues: [], suggestions: [s(9), s(null)],
  dishIdeas: [], model: 'm', createdAt: '',
}

describe('ReviewPanel', () => {
  it('disables apply for unmatched suggestion', async () => {
    const w = mount(ReviewPanel, { props: { review, items: [] } })
    const [ok, unmatched] = w.findAll('button')
    expect(ok!.attributes('disabled')).toBeUndefined()
    expect(unmatched!.attributes('disabled')).toBeDefined()
    expect(unmatched!.attributes('title')).toBe('Nguyên liệu này chưa có trong danh mục')
    await ok!.trigger('click')
    expect(w.emitted('apply')![0]).toEqual([review.suggestions[0]])
  })
})
