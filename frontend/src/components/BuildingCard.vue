<script setup lang="ts">
import { computed } from 'vue'
import type { BuildingResult } from '@/types/ledger'
import { SUMMARY_FIELDS } from '@/utils/buildingFields'
import { num, text } from '@/utils/format'
import { SERVICE_STATUS_LABEL } from '@/utils/status'
import CardShell from './CardShell.vue'
import StatusBadge from './StatusBadge.vue'

const props = defineProps<{ building: BuildingResult }>()

const DEFAULT_MESSAGE: Record<string, string> = {
  NOT_FOUND: '등록된 건축물대장이 없습니다.',
  MISMATCH:
    '요청한 필지와 응답이 달라 결과를 표시하지 않습니다. 원본 JSON에서 응답을 확인할 수 있습니다.',
  AUTH_ERROR:
    '건축HUB 인증에 실패했습니다. 관리자는 DATA_GO_KR_API_KEY(Decoding 키)를 확인해 주세요.',
  RATE_LIMITED: '건축HUB 호출 한도에 걸렸습니다. 잠시 후 다시 시도해 주세요.',
  TIMEOUT: '건축HUB 응답이 늦어 결과를 받지 못했습니다.',
  ERROR: '건축HUB 응답을 처리하지 못했습니다.',
  NOT_CONFIGURED: '건축HUB 키가 설정되지 않았습니다(관리자 설정 필요).',
}

const isOk = computed(() => props.building.status === 'OK')
const statusMessage = computed(() => {
  if (isOk.value) return null
  if (props.building.status === 'NOT_FOUND') return DEFAULT_MESSAGE.NOT_FOUND
  if (props.building.status === 'MISMATCH') return DEFAULT_MESSAGE.MISMATCH
  return props.building.message ?? DEFAULT_MESSAGE[props.building.status] ?? null
})

const summaryRows = computed(() => {
  const s = props.building.summary
  if (!s) return []
  return SUMMARY_FIELDS.map((f) => ({ label: f.label, value: f.format(s[f.key]) }))
})

/** 동별 표: 여러 동이거나 총괄표제부 기준 요약일 때(계획서 8.3-6). */
const showTitles = computed(
  () =>
    props.building.titles.length > 1 ||
    (props.building.titles.length === 1 && props.building.summary_basis === '총괄표제부'),
)
// Phase 2: 직전 스냅샷과 비교해 값이 바뀐 필드를 강조하는 자리(계획서 2장 제외 항목, 10.3 W2 확장).
</script>

<template>
  <CardShell title="건축물대장" :subtitle="building.source">
    <template #actions>
      <span v-if="building.summary_basis" class="text-xs text-slate-500">
        {{ building.summary_basis }} 기준
      </span>
      <StatusBadge
        :value="building.status"
        :label="SERVICE_STATUS_LABEL[building.status] ?? building.status"
      />
    </template>

    <p
      v-if="statusMessage"
      data-testid="building-message"
      class="rounded-md bg-slate-50 px-3 py-2 text-slate-700"
    >
      {{ statusMessage }}
    </p>

    <template v-if="isOk">
      <p
        v-if="building.excluded_count > 0"
        data-testid="building-excluded"
        class="mb-3 rounded-md border border-amber-300 bg-amber-50 px-3 py-2 text-amber-900"
      >
        일부 응답이 요청 필지와 달라 제외했습니다 {{ building.excluded_count }}건
      </p>
      <ul
        v-if="building.warnings.length"
        class="mb-3 list-disc space-y-0.5 pl-5 text-xs text-amber-800"
      >
        <li v-for="(w, i) in building.warnings" :key="i">{{ w }}</li>
      </ul>

      <table v-if="summaryRows.length" class="w-full table-fixed text-sm">
        <caption class="sr-only">
          건축물대장 요약
        </caption>
        <tbody class="grid grid-cols-1 sm:grid-cols-2 sm:gap-x-6">
          <tr
            v-for="row in summaryRows"
            :key="row.label"
            class="grid grid-cols-[7.5rem_1fr] gap-2 border-b border-slate-100 py-1.5"
          >
            <th scope="row" class="text-left font-normal text-slate-500">{{ row.label }}</th>
            <td class="break-words">{{ row.value }}</td>
          </tr>
        </tbody>
      </table>

      <div v-if="showTitles" class="mt-4">
        <h3 class="mb-2 text-sm font-semibold text-slate-800">
          동별 표제부 {{ building.titles.length }}건
        </h3>
        <div class="overflow-x-auto">
          <table class="w-full min-w-[32rem] text-left text-sm">
            <thead class="bg-slate-50 text-xs text-slate-500">
              <tr>
                <th scope="col" class="px-2 py-1.5 font-medium">동명</th>
                <th scope="col" class="px-2 py-1.5 font-medium">주용도</th>
                <th scope="col" class="px-2 py-1.5 text-right font-medium">연면적</th>
                <th scope="col" class="px-2 py-1.5 text-right font-medium">층수(지상/지하)</th>
                <th scope="col" class="px-2 py-1.5 font-medium">사용승인일</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr v-for="(row, i) in building.titles" :key="i">
                <td class="px-2 py-1.5">{{ text(row.dong_nm ?? row.bld_nm) }}</td>
                <td class="px-2 py-1.5">{{ text(row.main_purps) }}</td>
                <td class="px-2 py-1.5 text-right tabular-nums">{{ num(row.tot_area, '㎡') }}</td>
                <td class="px-2 py-1.5 text-right tabular-nums">
                  {{ num(row.grnd_flr_cnt, '', 0) }} / {{ num(row.ugrnd_flr_cnt, '', 0) }}
                </td>
                <td class="px-2 py-1.5">{{ text(row.use_apr_day) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </template>
  </CardShell>
</template>
