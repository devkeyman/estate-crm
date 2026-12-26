<script setup lang="ts">
import { computed } from 'vue'
import type { LookupRaw } from '@/types/ledger'
import { prettyJson } from '@/utils/format'
import CopyButton from './CopyButton.vue'

/**
 * 원본 JSON 접기 영역(계획서 6.4(4), 8.3-9).
 * 기본 닫힘, 펼치면 <pre>에 pretty JSON(보간만 사용, HTML 삽입 디렉티브 금지).
 * full을 넘기면 5번째 영역(이 API 응답 전체)을 붙인다.
 */
const props = withDefaults(
  defineProps<{
    raw?: Partial<LookupRaw> | null
    full?: unknown
    showFull?: boolean
  }>(),
  { raw: null, full: undefined, showFull: true },
)

interface Section {
  key: string
  label: string
  value: unknown
  json: string
  empty: boolean
}

const sections = computed<Section[]>(() => {
  const raw = props.raw ?? {}
  const list: { key: string; label: string; value: unknown }[] = [
    { key: 'juso', label: '주소검색', value: raw.juso },
    { key: 'getBrRecapTitleInfo', label: '건축물대장 총괄표제부', value: raw.getBrRecapTitleInfo },
    { key: 'getBrTitleInfo', label: '건축물대장 표제부', value: raw.getBrTitleInfo },
    { key: 'getLandUseAttr', label: '토지이용계획', value: raw.getLandUseAttr },
  ]
  if (props.showFull && props.full !== undefined) {
    list.push({ key: 'full', label: '이 API 응답 전체', value: props.full })
  }
  return list.map((s) => ({
    ...s,
    empty: s.value === null || s.value === undefined,
    json: prettyJson(s.value ?? null),
  }))
})
</script>

<template>
  <section aria-labelledby="raw-json-heading" class="space-y-2">
    <h2 id="raw-json-heading" class="text-base font-semibold text-slate-900">원본 JSON 보기</h2>
    <details
      v-for="s in sections"
      :key="s.key"
      :data-key="s.key"
      class="group rounded-lg border border-slate-200 bg-white"
    >
      <summary
        class="flex cursor-pointer list-none items-center justify-between gap-2 px-4 py-2.5 text-sm font-medium text-slate-800 select-none hover:bg-slate-50 focus:outline-none focus-visible:ring-2 focus-visible:ring-slate-400"
      >
        <span class="flex items-center gap-2">
          <span
            class="inline-block text-slate-400 transition group-open:rotate-90"
            aria-hidden="true"
            >&rsaquo;</span
          >
          {{ s.label }}
          <span v-if="s.empty" class="text-xs font-normal text-slate-400">원문 없음</span>
        </span>
        <code class="font-mono text-xs text-slate-400">{{ s.key }}</code>
      </summary>
      <div class="border-t border-slate-100 px-4 py-3">
        <div class="mb-2 flex justify-end">
          <CopyButton :value="s.json" :label="`${s.label} 복사`" :disabled="s.empty" />
        </div>
        <pre
          class="max-h-[28rem] overflow-x-auto overflow-y-auto rounded-md bg-slate-900 p-3 text-xs leading-relaxed text-slate-100"
          >{{ s.json }}</pre>
      </div>
    </details>
  </section>
</template>
