<script setup lang="ts">
import type { AiReview, BowlItem, IssueType, Suggestion, SuggestionAction } from '@/api/bowls'
import { blockReason } from '@/features/bowl/applySuggestion'
import { formatQuantity } from '@/utils/units'
import ScoreRing from './ScoreRing.vue'

defineProps<{ review: AiReview; items: BowlItem[]; busy?: boolean }>()
const emit = defineEmits<{ apply: [Suggestion] }>()

const ISSUE: Record<IssueType, string> = { PROPORTION: 'Tỉ lệ', CONFLICT: 'Không hợp', MISSING: 'Còn thiếu' }
const ACTION: Record<SuggestionAction, string> = { ADD: 'Thêm', REMOVE: 'Bỏ', ADJUST: 'Chỉnh' }
</script>

<template>
  <article class="review" aria-label="Nhận xét của AI">
    <header class="head">
      <ScoreRing v-if="review.score !== null" :score="review.score" />
      <p class="summary">{{ review.summary }}</p>
    </header>

    <section v-if="review.issues.length">
      <h3>Vấn đề</h3>
      <ul class="issues">
        <li v-for="(i, k) in review.issues" :key="k"><span class="badge">{{ ISSUE[i.type] }}</span>{{ i.message }}</li>
      </ul>
    </section>

    <section v-if="review.suggestions.length">
      <h3>Đề xuất</h3>
      <ul class="suggestions">
        <li v-for="(s, k) in review.suggestions" :key="k">
          <div>
            <strong>{{ ACTION[s.action] }} <span aria-hidden="true">{{ s.emoji }}</span>{{ s.ingredient }}</strong>
            <span v-if="s.action !== 'REMOVE' && s.quantity !== null && s.unit" class="qty num">
              {{ formatQuantity(s.quantity, s.unit) }}</span>
            <p>{{ s.reason }}</p>
          </div>
          <button type="button" class="btn" :disabled="busy || !!blockReason(items, s)"
            :title="blockReason(items, s) ?? undefined" @click="emit('apply', s)">Áp dụng</button>
        </li>
      </ul>
    </section>

    <section v-if="review.dishIdeas.length">
      <h3>Có thể nấu thành</h3>
      <ul class="ideas">
        <li v-for="(d, k) in review.dishIdeas" :key="k"><strong>{{ d.name }}</strong><span v-if="d.description">{{ d.description }}</span></li>
      </ul>
    </section>
  </article>
</template>

<style scoped>
.review { display: flex; flex-direction: column; gap: 1.25rem; }
.head { display: flex; align-items: center; gap: 1rem; }
.summary { margin: 0; font-size: 1.05rem; }
h3 { margin: 0 0 0.5rem; font-size: 1.05rem; }
ul { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 0.5rem; }
.issues li { display: flex; align-items: baseline; gap: 0.5rem; }
.badge { flex: none; padding: 0.1rem 0.6rem; border-radius: 999px; background: var(--lime-soft); color: var(--accent-deep); font-size: 0.85rem; font-weight: 600; }
.suggestions li { display: flex; align-items: center; justify-content: space-between; gap: 1rem; padding: 0.75rem 1rem; background: var(--sage); border-radius: var(--radius-lg); }
.suggestions strong span { margin-right: 0.25rem; }
.suggestions p { margin: 0.15rem 0 0; color: var(--muted); }
.qty { margin-left: 0.5rem; color: var(--accent-deep); font-weight: 600; }
.suggestions .btn { flex: none; background: var(--surface); }
.ideas li { display: flex; flex-direction: column; }
.ideas span { color: var(--muted); }
</style>
