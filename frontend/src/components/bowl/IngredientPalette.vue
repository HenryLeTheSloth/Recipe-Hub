<script setup lang="ts">
import { computed, ref } from 'vue'
import { GROUP_LABELS, type Ingredient, type IngredientGroup } from '@/api/catalog'
import { slugify } from '@/utils/slugify'

const props = defineProps<{ ingredients: Ingredient[]; picked: number[] }>()
const emit = defineEmits<{ pick: [Ingredient] }>()

const q = ref('')
const activeGroup = ref<IngredientGroup | null>(null)
const groups = computed(() =>
  (Object.keys(GROUP_LABELS) as IngredientGroup[]).filter((g) => props.ingredients.some((i) => i.group === g)))
const shownGroup = computed(() => (activeGroup.value && groups.value.includes(activeGroup.value) ? activeGroup.value : groups.value[0]))
// Đang tìm thì tìm khắp mọi nhóm, gõ không dấu vẫn ra.
const shown = computed(() => {
  const needle = slugify(q.value)
  return needle
    ? props.ingredients.filter((i) => slugify(i.name).includes(needle))
    : props.ingredients.filter((i) => i.group === shownGroup.value)
})
const inBowl = (id: number) => props.picked.includes(id)
const drag = (e: DragEvent, i: Ingredient) => e.dataTransfer?.setData('text/plain', String(i.id))
</script>

<template>
  <section class="palette" aria-labelledby="palette-title">
    <h2 id="palette-title">Nguyên liệu</h2>
    <input v-model="q" type="search" class="input" placeholder="Tìm nguyên liệu, gõ không dấu cũng được"
      aria-label="Tìm nguyên liệu" />
    <div v-if="!q.trim()" class="groups" role="group" aria-label="Nhóm nguyên liệu">
      <button v-for="g in groups" :key="g" type="button" class="group" :aria-pressed="g === shownGroup"
        aria-controls="palette-cells" @click="activeGroup = g">{{ GROUP_LABELS[g] }}</button>
    </div>
    <div id="palette-cells" class="cells" role="group" aria-label="Chạm hoặc kéo vào bát">
      <button v-for="i in shown" :key="i.id" type="button" class="cell" draggable="true" :aria-pressed="inBowl(i.id)"
        @click="emit('pick', i)" @dragstart="drag($event, i)">
        <span aria-hidden="true">{{ inBowl(i.id) ? '✓' : i.emoji }}</span>{{ i.name }}
      </button>
      <p v-if="!shown.length" class="none">Không thấy “{{ q }}” trong danh mục.</p>
    </div>
  </section>
</template>

<style scoped>
.palette { padding: 1.25rem; background: var(--accent); color: #fff; border-radius: var(--radius-lg); }
@media (min-width: 720px) { .palette { padding: 1.75rem; border-radius: var(--radius-xl); } }
h2 { color: #fff; margin: 0 0 0.75rem; }
.input { width: 100%; border-color: transparent; border-radius: 999px; }
.palette :focus-visible { outline-color: var(--lime); }
.groups { display: flex; flex-wrap: wrap; gap: 0.35rem; margin: 1rem 0 0.75rem; }
.group {
  display: inline-flex; align-items: center; min-height: 44px; padding: 0.3rem 1rem;
  font: inherit; font-weight: 600; color: #fff; background: transparent;
  border: 1px solid rgb(255 255 255 / 0.35); border-radius: 999px; cursor: pointer; white-space: nowrap;
}
.group:hover { border-color: #fff; }
.group[aria-pressed='true'] { background: #fff; color: var(--accent-deep); border-color: #fff; }
.cells { display: flex; flex-wrap: wrap; gap: 0.4rem; margin-top: 1rem; }
.groups + .cells { margin-top: 0; }
.cell {
  display: inline-flex; align-items: center; gap: 0.4rem; min-height: 44px; padding: 0.3rem 0.9rem;
  font: inherit; font-size: 0.95rem; color: #fff; background: rgb(255 255 255 / 0.12);
  border: 1px solid transparent; border-radius: 999px; cursor: grab; white-space: nowrap;
}
.cell:hover { background: rgb(255 255 255 / 0.2); }
.cell[aria-pressed='true'] { background: var(--lime); color: var(--accent-deep); font-weight: 700; }
.none { margin: 0; color: #dfe9e2; }
</style>
