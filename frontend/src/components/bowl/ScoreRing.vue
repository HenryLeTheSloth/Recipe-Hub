<script setup lang="ts">
const props = defineProps<{ score: number }>()
const C = 2 * Math.PI * 26
</script>

<template>
  <svg class="ring" viewBox="0 0 64 64" role="img" :aria-label="`Điểm ${props.score} trên 100`">
    <circle cx="32" cy="32" r="26" class="track" />
    <circle cx="32" cy="32" r="26" class="value" :stroke-dasharray="`${(C * props.score) / 100} ${C}`" />
    <text x="32" y="32" class="num">{{ props.score }}</text>
  </svg>
</template>

<style scoped>
.ring { width: 4.5rem; height: 4.5rem; flex: none; }
circle { fill: none; stroke-width: 6; }
.track { stroke: var(--sage); }
.value { stroke: var(--accent); stroke-linecap: round; transform: rotate(-90deg); transform-origin: center; }
text { fill: var(--accent); font-weight: 800; font-size: 20px; text-anchor: middle; dominant-baseline: central; }
</style>
