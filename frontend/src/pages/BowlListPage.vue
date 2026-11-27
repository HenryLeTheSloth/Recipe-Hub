<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { messageFor } from '@/api/messages'
import { createBowl, deleteBowl, listBowls, type BowlSummary } from '@/api/bowls'

const router = useRouter()
const bowls = ref<BowlSummary[] | null>(null)
const name = ref('')
const error = ref('')

const load = () => listBowls().then((b) => (bowls.value = b), (e) => (error.value = messageFor(e)))
load()

async function create() {
  error.value = ''
  try {
    const b = await createBowl(name.value.trim())
    router.push(`/bowl/${b.id}`)
  } catch (e) {
    error.value = messageFor(e)
  }
}

async function remove(b: BowlSummary) {
  if (!confirm(`Xóa bát “${b.name}”? Lịch sử nhận xét cũng mất.`)) return
  try {
    await deleteBowl(b.id)
    await load()
  } catch (e) {
    error.value = messageFor(e)
  }
}
</script>

<template>
  <section class="sheet bowls" aria-labelledby="bowls-title">
    <h1 id="bowls-title">Cái bát AI</h1>
    <p class="lede">Bỏ vào bát những gì định nấu, AI chấm điểm độ hợp, chỉ ra chỗ lệch và gợi ý chỉnh.</p>
    <form class="new" @submit.prevent="create">
      <input v-model="name" class="input" maxlength="60" required placeholder="Tên bát, ví dụ Trứng sốt cà" aria-label="Tên bát mới" />
      <button class="btn primary" :disabled="!name.trim()">Tạo bát</button>
    </form>
    <p v-if="error" class="form-error">{{ error }}</p>
    <template v-if="bowls">
      <p v-if="!bowls.length" class="empty">Chưa có bát nào. Đặt tên cho bát đầu tiên ở trên.</p>
      <ul class="rows">
        <li v-for="b in bowls" :key="b.id">
          <RouterLink :to="`/bowl/${b.id}`" class="title">{{ b.name }}</RouterLink>
          <span class="meta num">{{ b.itemCount }} nguyên liệu</span>
          <span v-if="b.lastScore !== null" class="score num">{{ b.lastScore }} điểm</span>
          <button type="button" class="link-btn danger" @click="remove(b)">Xóa</button>
        </li>
      </ul>
    </template>
  </section>
</template>

<style scoped>
.bowls { max-width: 900px; margin: 0.5rem auto 0; }
.lede { margin: -0.5rem 0 1.25rem; color: var(--muted); }
.new { display: flex; flex-wrap: wrap; gap: 0.5rem; margin-bottom: 1rem; }
.new .input { flex: 1 1 16rem; }
.empty { margin: 1.5rem 0; color: var(--muted); }
.rows { list-style: none; padding: 0; margin: 0; }
.rows li { display: flex; flex-wrap: wrap; gap: 0.25rem 1rem; align-items: center; padding: 0.5rem 0; border-bottom: 1px solid var(--border); }
.title { flex: 1 1 240px; color: var(--text); font-weight: 600; font-size: 1.05rem; text-decoration: none; padding: 0.5rem 0; }
.title:hover { color: var(--accent); }
.meta { color: var(--muted); }
.score { padding: 0.1rem 0.6rem; border-radius: 999px; background: var(--lime-soft); color: var(--accent-deep); font-weight: 600; font-size: 0.9rem; }
</style>
