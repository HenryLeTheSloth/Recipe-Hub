import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import { api, ApiError } from '@/api/http'
import BowlPage from '../BowlPage.vue'

vi.mock('@/api/http', async (orig) => {
  const http = await orig<typeof import('@/api/http')>()
  return { ...http, api: vi.fn<typeof http.api>() }
})

const egg = { ingredientId: 3, name: 'Trứng gà', emoji: '🥚', group: 'EGG_DAIRY', quantity: 3, unit: 'PIECE' }
const bowl = (items: unknown[]) => ({ id: 1, name: 'Trứng sốt cà', items, updatedAt: '' })
const review = { id: 5, status: 'SUCCESS', score: 72, summary: 'Ổn', issues: [], suggestions: [], dishIdeas: [], model: 'm', createdAt: '' }

function stub(items: unknown[], used = 0, onPost?: () => unknown) {
  vi.mocked(api).mockImplementation(async (path: string, init?: RequestInit) => {
    if (path === '/bowls/1' && init?.method === 'PUT') return bowl(items)
    if (path === '/bowls/1') return bowl(items)
    if (path === '/bowls/1/reviews' && init?.method === 'POST') return onPost ? onPost() : review
    if (path === '/bowls/1/reviews') return []
    if (path === '/me/ai-quota') return { used, limit: 20 }
    return []
  })
}

async function mountPage() {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/bowl/:id', component: BowlPage }, { path: '/:rest(.*)*', component: { render: () => null } }],
  })
  await router.push('/bowl/1')
  await router.isReady()
  const w = mount(BowlPage, { global: { plugins: [createPinia(), router] } })
  await flushPromises()
  return w
}
const reviewButton = (w: Awaited<ReturnType<typeof mountPage>>) => w.findAll('button').find((b) => b.text() === 'AI nhận xét')!

describe('BowlPage', () => {
  beforeEach(() => vi.resetAllMocks())

  it('review button disabled for empty bowl', async () => {
    stub([])
    const w = await mountPage()
    expect(reviewButton(w).attributes('disabled')).toBeDefined()
  })

  it('review button disabled when quota used up', async () => {
    stub([egg], 20)
    const w = await mountPage()
    expect(w.text()).toContain('Còn 0/20 lượt hôm nay')
    expect(reviewButton(w).attributes('disabled')).toBeDefined()
  })

  it('saves dirty bowl before requesting review', async () => {
    stub([egg])
    const w = await mountPage()
    await w.find('input[type=number]').setValue('4')
    expect(w.text()).toContain('Chưa lưu')
    await reviewButton(w).trigger('click')
    await flushPromises()
    const writes = vi.mocked(api).mock.calls.filter(([, init]) => init?.method).map(([p, init]) => `${init!.method} ${p}`)
    expect(writes).toEqual(['PUT /bowls/1', 'POST /bowls/1/reviews'])
    expect(w.text()).toContain('Ổn')
  })

  it('shows quota message on 429', async () => {
    stub([egg], 19, () => {
      throw new ApiError(429, 'Bạn đã dùng hết 20 lượt AI hôm nay', 'AI_QUOTA_EXCEEDED')
    })
    const w = await mountPage()
    await reviewButton(w).trigger('click')
    await flushPromises()
    expect(w.find('[role=alert]').text()).toBe('Bạn đã dùng hết 20 lượt AI hôm nay')
  })
})
