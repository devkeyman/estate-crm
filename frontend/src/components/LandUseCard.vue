<script setup lang="ts">
import { computed } from 'vue'
import type { LandUseItem, LandUseResult } from '@/types/ledger'
import { text } from '@/utils/format'
import { SERVICE_STATUS_LABEL } from '@/utils/status'
import CardShell from './CardShell.vue'
import StatusBadge from './StatusBadge.vue'

const props = defineProps<{ landUse: LandUseResult }>()

const DEFAULT_MESSAGE: Record<string, string> = {
  NOT_FOUND: '토지이용계획 정보가 없습니다.',
  MISMATCH:
    '요청한 필지와 응답이 달라 결과를 표시하지 않습니다. 원본 JSON에서 응답을 확인할 수 있습니다.',
  AUTH_ERROR:
    'VWorld 인증에 실패했습니다. 관리자는 VWORLD_API_KEY와 등록 도메인(VWORLD_DOMAIN)을 확인해 주세요.',
  RATE_LIMITED: 'VWorld 호출 한도에 걸렸습니다. 잠시 후 다시 시도해 주세요.',
  TIMEOUT: 'VWorld 응답이 늦어 결과를 받지 못했습니다.',
  ERROR: 'VWorld 응답을 처리하지 못했습니다.',
  NOT_CONFIGURED: 'VWorld 키가 설정되지 않았습니다(관리자 설정 필요).',
}

const isOk = computed(() => props.landUse.status === 'OK')
const statusMessage = computed(() => {
  if (isOk.value) return null
  const s = props.landUse.status
  if (s === 'NOT_FOUND' || s === 'MISMATCH') return DEFAULT_MESSAGE[s]
  return props.landUse.message ?? DEFAULT_MESSAGE[s] ?? null
})

interface Group {
  label: string
  items: LandUseItem[]
}

/**
 * 포함 먼저, 저촉 다음(계획서 4.4). 실측(2026-12-26)에서 VWorld cnflcAtNm에 접함(cnflcAt 3)도 나와 셋째 묶음으로 둔다.
 * 그 밖의 값은 기타로 묶는다.
 */
const groups = computed<Group[]>(() => {
  const included: LandUseItem[] = []
  const conflict: LandUseItem[] = []
  const adjacent: LandUseItem[] = []
  const other: LandUseItem[] = []
  for (const item of props.landUse.items) {
    if (item.cnflc === '포함') included.push(item)
    else if (item.cnflc === '저촉') conflict.push(item)
    else if (item.cnflc === '접함') adjacent.push(item)
    else other.push(item)
  }
  return [
    { label: '포함', items: included },
    { label: '저촉', items: conflict },
    { label: '접함', items: adjacent },
    { label: '기타', items: other },
  ].filter((g) => g.items.length > 0)
})
</script>

<template>
  <CardShell title="토지이용계획" :subtitle="landUse.source">
    <template #actions>
      <StatusBadge
        :value="landUse.status"
        :label="SERVICE_STATUS_LABEL[landUse.status] ?? landUse.status"
      />
    </template>

    <p
      v-if="statusMessage"
      data-testid="land-use-message"
      class="rounded-md bg-slate-50 px-3 py-2 text-slate-700"
    >
      {{ statusMessage }}
    </p>

    <template v-if="isOk">
      <div class="mb-3 flex flex-wrap items-center gap-2">
        <span class="text-xs text-slate-500">대표 용도지역</span>
        <template v-if="landUse.representative.length">
          <span
            v-for="name in landUse.representative"
            :key="name"
            data-testid="representative"
            class="rounded-full bg-indigo-600 px-2.5 py-0.5 text-xs font-semibold text-white"
          >
            {{ name }}
          </span>
        </template>
        <span v-else>—</span>
      </div>
      <p class="mb-3 text-xs text-slate-500">
        대표 용도지역은 응답 코드로 고른 참고 표시이며, 전체 목록이 본문입니다. 기준일(최신)
        {{ text(landUse.updated_at) }} · PNU <span class="font-mono">{{ text(landUse.pnu) }}</span>
      </p>
      <ul
        v-if="landUse.warnings.length"
        class="mb-3 list-disc space-y-0.5 pl-5 text-xs text-amber-800"
      >
        <li v-for="(w, i) in landUse.warnings" :key="i">{{ w }}</li>
      </ul>

      <div class="space-y-4">
        <div v-for="group in groups" :key="group.label">
          <h3 class="mb-1.5 text-sm font-semibold text-slate-800">
            {{ group.label }}
            <span class="font-normal text-slate-500">{{ group.items.length }}건</span>
          </h3>
          <div class="overflow-x-auto">
            <table class="w-full min-w-[26rem] text-left text-sm">
              <thead class="bg-slate-50 text-xs text-slate-500">
                <tr>
                  <th scope="col" class="px-2 py-1.5 font-medium">구분</th>
                  <th scope="col" class="px-2 py-1.5 font-medium">명칭</th>
                  <th scope="col" class="px-2 py-1.5 font-medium">코드</th>
                  <th scope="col" class="px-2 py-1.5 font-medium">기준일</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                <tr v-for="(item, i) in group.items" :key="`${item.code}-${i}`">
                  <td class="px-2 py-1.5">{{ text(item.cnflc) }}</td>
                  <td class="px-2 py-1.5">{{ text(item.name) }}</td>
                  <td class="px-2 py-1.5 font-mono text-xs">{{ text(item.code) }}</td>
                  <td class="px-2 py-1.5 tabular-nums">{{ text(item.updated) }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </template>
  </CardShell>
</template>
