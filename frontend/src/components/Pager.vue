<script setup lang="ts">
import { computed } from 'vue'

/** page는 0부터(api-contract 3장). */
const props = defineProps<{
  page: number
  totalPages: number
  totalElements: number
  disabled?: boolean
}>()
const emit = defineEmits<{ change: [page: number] }>()

const human = computed(() => (props.totalPages === 0 ? 0 : props.page + 1))
</script>

<template>
  <nav class="flex flex-wrap items-center justify-between gap-2 text-sm" aria-label="페이지 이동">
    <p class="text-slate-500">총 {{ totalElements.toLocaleString('ko-KR') }}건</p>
    <div class="flex items-center gap-2">
      <button
        type="button"
        class="rounded-md border border-slate-300 bg-white px-3 py-1 hover:bg-slate-50 disabled:opacity-40"
        :disabled="disabled || page <= 0"
        @click="emit('change', page - 1)"
      >
        이전
      </button>
      <span class="tabular-nums text-slate-600" aria-current="page"
        >{{ human }} / {{ totalPages }}</span
      >
      <button
        type="button"
        class="rounded-md border border-slate-300 bg-white px-3 py-1 hover:bg-slate-50 disabled:opacity-40"
        :disabled="disabled || page + 1 >= totalPages"
        @click="emit('change', page + 1)"
      >
        다음
      </button>
    </div>
  </nav>
</template>
