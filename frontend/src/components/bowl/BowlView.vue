<script setup lang="ts">
import { ref } from 'vue'
import type { BowlItem } from '@/api/bowls'
import { MAX_ITEMS } from '@/features/bowl/applySuggestion'
import { UNIT_LABELS, type Unit } from '@/utils/units'

const items = defineModel<BowlItem[]>({ required: true })
const emit = defineEmits<{ add: [ingredientId: number] }>()

const over = ref(false)
function drop(e: DragEvent) {
  over.value = false
  const id = Number(e.dataTransfer?.getData('text/plain'))
  if (id) emit('add', id)
}
const set = (i: number, patch: Partial<BowlItem>) =>
  (items.value = items.value.map((it, k) => (k === i ? { ...it, ...patch } : it)))
const remove = (i: number) => (items.value = items.value.filter((_, k) => k !== i))
</script>

<template>
  <div class="bowl" :class="{ over }" @dragover.prevent="over = true" @dragleave="over = false" @drop.prevent="drop">
    <p v-if="!items.length" class="empty">Bát đang trống. Chạm vào nguyên liệu hoặc kéo thả vào đây.</p>
    <TransitionGroup tag="ul" name="line" class="lines" aria-label="Trong bát">
      <li v-for="(it, i) in items" :key="it.ingredientId">
        <span class="name"><span aria-hidden="true">{{ it.emoji }}</span>{{ it.name }}</span>
        <input type="number" class="input qty" min="0.01" max="100000" step="any" :value="it.quantity"
          :aria-label="`Lượng ${it.name}`" :aria-invalid="!(it.quantity > 0)"
          @input="set(i, { quantity: Number(($event.target as HTMLInputElement).value) })" />
        <select class="input unit" :value="it.unit" :aria-label="`Đơn vị ${it.name}`"
          @change="set(i, { unit: ($event.target as HTMLSelectElement).value as Unit })">
          <option v-for="(label, u) in UNIT_LABELS" :key="u" :value="u">{{ label }}</option>
        </select>
        <button type="button" class="btn icon" :aria-label="`Bỏ ${it.name} khỏi bát`" @click="remove(i)">×</button>
      </li>
    </TransitionGroup>
    <p v-if="items.length >= MAX_ITEMS" class="hint" role="status">Bát đã đầy (tối đa {{ MAX_ITEMS }} nguyên liệu)</p>
  </div>
</template>

<style scoped>
.bowl { min-height: 8rem; padding: 0.5rem; border: 2px dashed var(--border); border-radius: var(--radius-lg); transition: border-color 0.15s, background-color 0.15s; }
.bowl.over { border-color: var(--accent); background: var(--sage); }
.empty { margin: 0; padding: 2rem 1rem; text-align: center; color: var(--muted); }
.lines { list-style: none; margin: 0; padding: 0; }
.lines li { display: grid; grid-template-columns: minmax(0, 1fr) 6rem 8.5rem 44px; align-items: center; gap: 0.5rem; padding: 0.35rem 0.25rem; }
.lines li + li { border-top: 1px solid var(--border); }
@media (max-width: 519px) {
  .lines li { grid-template-columns: minmax(0, 1fr) 5.5rem 44px; }
  .lines .name { grid-column: 1 / -1; }
}
.name { display: inline-flex; gap: 0.4rem; font-weight: 600; overflow-wrap: anywhere; }
.qty { width: 100%; text-align: right; }
.qty[aria-invalid='true'] { border-color: var(--danger); }
.unit { width: 100%; }
.btn.icon { font-size: 1.25rem; border-color: var(--border); }
.hint { margin: 0.5rem 0.25rem 0; }
.line-enter-active, .line-leave-active { transition: opacity 0.2s var(--ease-out), transform 0.2s var(--ease-out); }
.line-enter-from, .line-leave-to { opacity: 0; transform: translateY(-6px); }
</style>
