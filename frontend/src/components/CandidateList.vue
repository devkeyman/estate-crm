<script setup lang="ts">
import type { Candidate } from '@/types/ledger'
import { text } from '@/utils/format'

withDefaults(
  defineProps<{
    candidates: Candidate[]
    disabled?: boolean
    selectedPnu?: string | null
  }>(),
  { disabled: false, selectedPnu: null },
)

const emit = defineEmits<{ select: [candidate: Candidate] }>()
</script>

<template>
  <section aria-labelledby="candidate-heading" class="space-y-3">
    <h2 id="candidate-heading" class="text-base font-semibold text-slate-900">
      주소 후보 {{ candidates.length }}건
      <span class="ml-1 text-sm font-normal text-slate-500">조회할 주소를 하나 골라 주세요.</span>
    </h2>
    <p v-if="candidates.length === 0" class="text-sm text-slate-500">표시할 후보가 없습니다.</p>
    <ul class="grid gap-2 md:grid-cols-2">
      <li v-for="(c, i) in candidates" :key="`${c.pnu}-${i}`">
        <button
          type="button"
          class="w-full rounded-lg border bg-white px-4 py-3 text-left text-sm shadow-sm transition hover:border-slate-400 hover:bg-slate-50 focus:outline-none focus-visible:ring-2 focus-visible:ring-slate-500 disabled:cursor-wait disabled:opacity-60"
          :class="
            selectedPnu === c.pnu ? 'border-slate-800 ring-1 ring-slate-800' : 'border-slate-200'
          "
          :disabled="disabled"
          :aria-current="selectedPnu === c.pnu ? 'true' : undefined"
          @click="emit('select', c)"
        >
          <span class="block font-medium text-slate-900">{{ text(c.road_address) }}</span>
          <span class="mt-0.5 block text-slate-600">{{ text(c.jibun_address) }}</span>
          <span class="mt-1 flex flex-wrap gap-x-3 text-xs text-slate-500">
            <span>건물명 {{ text(c.building_name) }}</span>
            <span>우편번호 {{ text(c.zip_code) }}</span>
            <span class="font-mono">PNU {{ text(c.pnu) }}</span>
          </span>
        </button>
      </li>
    </ul>
  </section>
</template>
