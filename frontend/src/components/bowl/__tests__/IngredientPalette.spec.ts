import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import type { Ingredient } from '@/api/catalog'
import IngredientPalette from '../IngredientPalette.vue'

const ing = (id: number, name: string, group: Ingredient['group']): Ingredient =>
  ({ id, name, slug: '', group, emoji: null, status: 'APPROVED' })

describe('IngredientPalette', () => {
  it('finds Vietnamese names without diacritics', async () => {
    const w = mount(IngredientPalette, {
      props: { ingredients: [ing(1, 'Thịt bò', 'MEAT'), ing(2, 'Cà chua', 'VEGETABLE'), ing(3, 'Cà rốt', 'VEGETABLE')], picked: [] },
    })
    await w.find('input[type=search]').setValue('ca chua')
    const cells = w.findAll('.cell').map((c) => c.text())
    expect(cells).toEqual(['Cà chua'])
    await w.find('.cell').trigger('click')
    expect(w.emitted('pick')![0]).toEqual([expect.objectContaining({ id: 2 })])
  })
})
