<script setup lang="ts">
import { computed } from 'vue'
import type { OfficialDocumentSlot, OfficialDocuments } from '@/types/ledger'
import { text } from '@/utils/format'

/**
 * 공식 발급본 슬롯(계획서 6.5). 미연동 표시만 하며 가짜 데이터·발급번호를 넣지 않는다.
 * 서버 응답이 없을 때도 슬롯 자리와 안내만 보여 준다.
 */
const props = withDefaults(defineProps<{ documents?: OfficialDocuments | null }>(), {
  documents: null,
})

interface SlotView {
  key: string
  badge: string
  slot: OfficialDocumentSlot
}

const FALLBACK: OfficialDocuments = {
  registry: {
    name: '등기부등본',
    connected: false,
    planned_provider: 'CODEF (클라이언트 현재 사용 중)',
    status: 'NOT_INTEGRATED',
    message: '이 PoC에서는 조회하지 않습니다. 운영 단계에서 CODEF 발급 API로 연동할 예정입니다.',
  },
  cadastral_map: {
    name: '지적도 등본',
    connected: false,
    planned_provider: '대행사 3자 발급 또는 정부24 반자동',
    status: 'NOT_INTEGRATED',
    message:
      '이 PoC에서는 조회하지 않습니다. 공식 발급본은 대행 또는 정부24 반자동 경로로 연동할 예정입니다.',
  },
}

const slots = computed<SlotView[]>(() => {
  const docs = props.documents ?? FALLBACK
  return [
    { key: 'registry', badge: '연동 예정 슬롯 (CODEF)', slot: docs.registry ?? FALLBACK.registry },
    {
      key: 'cadastral_map',
      badge: '연동 예정 슬롯 (대행·정부24)',
      slot: docs.cadastral_map ?? FALLBACK.cadastral_map,
    },
  ]
})
</script>

<template>
  <section aria-labelledby="official-docs-heading" class="space-y-2">
    <h2 id="official-docs-heading" class="text-base font-semibold text-slate-900">공식 발급본</h2>
    <div class="grid gap-3 md:grid-cols-2">
      <article
        v-for="item in slots"
        :key="item.key"
        :data-testid="`official-${item.key}`"
        class="rounded-xl bg-slate-100 px-4 py-3 text-sm text-slate-600"
        :class="
          item.slot.connected
            ? 'border border-slate-300'
            : 'border-2 border-dashed border-slate-300'
        "
      >
        <header class="flex flex-wrap items-center justify-between gap-2">
          <h3 class="font-semibold text-slate-700">{{ item.slot.name }}</h3>
          <span
            class="rounded-full bg-slate-200 px-2 py-0.5 text-xs font-medium text-slate-600 ring-1 ring-slate-300 ring-inset"
          >
            {{ item.badge }}
          </span>
        </header>
        <p class="mt-2">{{ item.slot.message }}</p>
        <dl class="mt-2 grid grid-cols-[5.5rem_1fr] gap-x-2 gap-y-0.5 text-xs">
          <dt class="text-slate-500">연동 예정</dt>
          <dd>{{ text(item.slot.planned_provider) }}</dd>
          <dt class="text-slate-500">상태</dt>
          <dd class="font-mono">{{ text(item.slot.status) }}</dd>
        </dl>
      </article>
    </div>
  </section>
</template>
