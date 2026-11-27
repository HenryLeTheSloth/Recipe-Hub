<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { listIngredients, type Ingredient } from '@/api/catalog'
import { messageFor } from '@/api/messages'
import {
  bowlToRecipe, getBowl, getQuota, listReviews, reviewBowl, saveBowl,
  type AiQuota, type AiReview, type Bowl, type BowlItem, type Suggestion,
} from '@/api/bowls'
import { applySuggestion, MAX_ITEMS } from '@/features/bowl/applySuggestion'
import IngredientPalette from '@/components/bowl/IngredientPalette.vue'
import BowlView from '@/components/bowl/BowlView.vue'
import ReviewPanel from '@/components/bowl/ReviewPanel.vue'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const id = Number(route.params.id)

const ingredients = ref<Ingredient[]>([])
const name = ref('')
const items = ref<BowlItem[]>([])
const saved = ref('')
const loaded = ref(false)
const history = ref<AiReview[]>([])
const shownId = ref<number | null>(null)
const quota = ref<AiQuota | null>(null)
const busy = ref<'' | 'save' | 'review' | 'recipe'>('')
const error = ref('')

const snapshot = () => JSON.stringify([name.value.trim(), items.value.map((i) => [i.ingredientId, i.quantity, i.unit])])
function reset(b: Bowl) {
  name.value = b.name
  items.value = b.items
  saved.value = snapshot()
}
const dirty = computed(() => loaded.value && snapshot() !== saved.value)
const valid = computed(() => name.value.trim().length > 0 && items.value.every((i) => i.quantity > 0 && i.quantity <= 100000))
const quotaLeft = computed(() => (quota.value ? Math.max(0, quota.value.limit - quota.value.used) : null))
const canReview = computed(() => !busy.value && items.value.length > 0 && valid.value && quotaLeft.value !== 0)
const shown = computed(() => history.value.find((r) => r.id === shownId.value) ?? history.value.find((r) => r.status === 'SUCCESS'))
const refreshQuota = () => getQuota().then((q) => (quota.value = q), () => {})

Promise.all([getBowl(id), listReviews(id)]).then(([b, h]) => {
  reset(b)
  history.value = h
  loaded.value = true
}, (e) => (error.value = messageFor(e)))
listIngredients().then((i) => (ingredients.value = i), () => {})
refreshQuota()

async function run(kind: typeof busy.value, fn: () => Promise<void>) {
  busy.value = kind
  error.value = ''
  try {
    await fn()
  } catch (e) {
    error.value = messageFor(e)
  } finally {
    busy.value = ''
  }
}
const save = async () => reset(await saveBowl(id, name.value.trim(), items.value))
const saveIfDirty = async () => { if (dirty.value) await save() }

function add(ing: Ingredient | undefined) {
  if (!ing || items.value.some((i) => i.ingredientId === ing.id) || items.value.length >= MAX_ITEMS) return
  items.value = [...items.value, { ingredientId: ing.id, name: ing.name, emoji: ing.emoji, group: ing.group, quantity: 100, unit: 'G' }]
}
const addById = (ingredientId: number) => add(ingredients.value.find((i) => i.id === ingredientId))

const review = () => run('review', async () => {
  try {
    await saveIfDirty()
    const r = await reviewBowl(id)
    history.value = [r, ...history.value]
    shownId.value = r.id
  } finally {
    refreshQuota() // lượt lỗi cũng bị tính
  }
})

// Áp dụng xong lưu luôn để lần nhận xét sau thấy đúng bát.
const apply = (s: Suggestion) => run('save', async () => {
  items.value = applySuggestion(items.value, s, ingredients.value.find((i) => i.id === s.ingredientId))
  await save()
})

const toRecipe = () => run('recipe', async () => {
  await saveIfDirty()
  const r = await bowlToRecipe(id)
  router.push(`/me/recipes/${r.id}/edit`)
})

const when = (iso: string) => new Date(iso).toLocaleString('vi-VN', { dateStyle: 'short', timeStyle: 'short' })
</script>

<template>
  <div class="bowl-page">
    <RouterLink to="/bowl" class="back">Tất cả bát</RouterLink>
    <p v-if="error && !loaded" class="form-error" role="alert">{{ error }}</p>
    <p v-if="!loaded && !error" class="hint">Đang mở bát…</p>
    <div v-if="loaded" class="layout">
      <IngredientPalette :ingredients="ingredients" :picked="items.map((i) => i.ingredientId)" @pick="add" />

      <div class="side">
        <section class="sheet" aria-labelledby="bowl-title">
          <h1 id="bowl-title" class="visually-hidden">{{ name || 'Cái bát' }}</h1>
          <div class="title-row">
            <input v-model="name" class="input name" maxlength="60" aria-label="Tên bát" />
            <span class="state" :data-dirty="dirty" aria-live="polite">{{ dirty ? 'Chưa lưu' : 'Đã lưu' }}</span>
            <button type="button" class="btn" :disabled="!dirty || !valid || !!busy" @click="run('save', save)">Lưu</button>
          </div>
          <BowlView v-model="items" @add="addById" />
          <div class="actions">
            <button type="button" class="btn lime" :disabled="!canReview" @click="review">
              {{ busy === 'review' ? 'AI đang nếm thử…' : 'AI nhận xét' }}</button>
            <span v-if="quotaLeft !== null" class="quota num">Còn {{ quotaLeft }}/{{ quota!.limit }} lượt hôm nay</span>
            <button v-if="auth.can('RECIPE_WRITE')" type="button" class="btn" :disabled="!items.length || !valid || !!busy"
              @click="toRecipe">Tạo công thức từ bát này</button>
          </div>
          <p v-if="error && loaded" class="form-error action-error" role="alert">{{ error }}</p>
        </section>

        <section class="sheet" aria-labelledby="review-title">
          <h2 id="review-title">Nhận xét</h2>
          <ReviewPanel v-if="shown" :review="shown" :items="items" :busy="!!busy" @apply="apply" />
          <p v-else class="hint">Chưa có nhận xét. Bỏ vài nguyên liệu vào bát rồi bấm “AI nhận xét”.</p>
          <details v-if="history.length > 1" class="history">
            <summary>Các lần nhận xét trước ({{ history.length }})</summary>
            <ul>
              <li v-for="r in history" :key="r.id">
                <button v-if="r.status === 'SUCCESS'" type="button" class="link-btn" :aria-current="r.id === shown?.id"
                  @click="shownId = r.id">{{ r.score }} điểm</button>
                <span v-else class="failed">Lỗi</span>
                <span class="hint">{{ when(r.createdAt) }}</span>
              </li>
            </ul>
          </details>
        </section>
      </div>
    </div>
  </div>
</template>

<style scoped>
.bowl-page { display: flex; flex-direction: column; gap: 1rem; }
.back { align-self: flex-start; font-weight: 600; display: inline-flex; align-items: center; min-height: 44px; }
.layout { display: grid; gap: 1.5rem; align-items: start; }
@media (min-width: 960px) {
  .layout { grid-template-columns: minmax(0, 1fr) minmax(0, 1.1fr); }
  .layout > .palette { position: sticky; top: 1rem; }
}
.side { display: flex; flex-direction: column; gap: 1.5rem; }
.visually-hidden { position: absolute; width: 1px; height: 1px; overflow: hidden; clip-path: inset(50%); white-space: nowrap; }
.title-row { display: flex; flex-wrap: wrap; align-items: center; gap: 0.5rem 0.75rem; margin-bottom: 1rem; }
.input.name { flex: 1 1 14rem; font-size: 1.35rem; font-weight: 800; }
.state { font-size: 0.85rem; font-weight: 600; color: var(--ok); }
.state[data-dirty='true'] { color: var(--star); }
.actions { display: flex; flex-wrap: wrap; align-items: center; gap: 0.75rem 1rem; margin-top: 1.25rem; }
.actions .lime { min-height: 48px; padding-inline: 1.5rem; }
.quota { color: var(--muted); font-size: 0.95rem; }
.action-error { margin-top: 0.75rem; }
.actions > .btn:not(.lime) { margin-left: auto; }
.history { margin-top: 1.5rem; border-top: 1px solid var(--border); padding-top: 0.75rem; }
.history summary { cursor: pointer; font-weight: 600; min-height: 44px; display: flex; align-items: center; }
.history ul { list-style: none; margin: 0; padding: 0; }
.history li { display: flex; align-items: center; gap: 1rem; }
.history [aria-current='true'] { font-weight: 700; text-decoration: none; }
.failed { color: var(--danger); font-weight: 600; padding: 0.6rem 0; }
</style>
