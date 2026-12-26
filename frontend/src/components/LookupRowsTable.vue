<script setup lang="ts">
import { RouterLink } from 'vue-router'
import type { LookupRow } from '@/types/ledger'
import { dateTime, ms, text } from '@/utils/format'
import { SERVICE_STATUS_LABEL } from '@/utils/status'
import StatusBadge from './StatusBadge.vue'

/** 수집 이력 행 표(대시보드·수집 이력 목록 공용, 계획서 8.5). */
withDefaults(defineProps<{ rows: LookupRow[]; compact?: boolean; caption?: string }>(), {
  compact: false,
  caption: '수집 이력',
})
</script>

<template>
  <div class="overflow-x-auto rounded-lg border border-slate-200 bg-white">
    <table class="w-full min-w-[48rem] text-left text-sm">
      <caption class="sr-only">
        {{
          caption
        }}
      </caption>
      <thead class="bg-slate-50 text-xs text-slate-500">
        <tr>
          <th scope="col" class="px-3 py-2 font-medium">시각</th>
          <th v-if="!compact" scope="col" class="px-3 py-2 font-medium">request_id</th>
          <th scope="col" class="px-3 py-2 font-medium">source</th>
          <th scope="col" class="px-3 py-2 font-medium">주소 / PNU</th>
          <th scope="col" class="px-3 py-2 font-medium">전체 상태</th>
          <th scope="col" class="px-3 py-2 font-medium">건축물대장</th>
          <th scope="col" class="px-3 py-2 font-medium">토지이용계획</th>
          <th scope="col" class="px-3 py-2 text-right font-medium">응답</th>
        </tr>
      </thead>
      <tbody class="divide-y divide-slate-100">
        <tr v-if="rows.length === 0">
          <td :colspan="compact ? 7 : 8" class="px-3 py-6 text-center text-slate-500">
            이력이 없습니다.
          </td>
        </tr>
        <tr v-for="row in rows" :key="row.id" class="hover:bg-slate-50">
          <td class="px-3 py-2 whitespace-nowrap tabular-nums">
            <RouterLink
              :to="`/admin/lookups/${row.id}`"
              class="text-slate-900 underline decoration-slate-300 underline-offset-2 hover:decoration-slate-700"
            >
              {{ dateTime(row.checked_at) }}
            </RouterLink>
          </td>
          <td v-if="!compact" class="px-3 py-2 font-mono text-xs">{{ row.request_id }}</td>
          <td class="px-3 py-2 text-xs">{{ row.source }}</td>
          <td class="max-w-[20rem] px-3 py-2">
            <span class="block truncate" :title="row.road_address ?? row.query_text ?? ''">
              {{ text(row.road_address ?? row.jibun_address ?? row.query_text) }}
            </span>
            <span class="block font-mono text-xs text-slate-500">{{ text(row.selected_pnu) }}</span>
          </td>
          <td class="px-3 py-2"><StatusBadge :value="row.status_code" /></td>
          <td class="px-3 py-2">
            <StatusBadge
              :value="row.building_status"
              :label="
                row.building_status
                  ? (SERVICE_STATUS_LABEL[row.building_status] ?? row.building_status)
                  : null
              "
            />
          </td>
          <td class="px-3 py-2">
            <StatusBadge
              :value="row.land_use_status"
              :label="
                row.land_use_status
                  ? (SERVICE_STATUS_LABEL[row.land_use_status] ?? row.land_use_status)
                  : null
              "
            />
          </td>
          <td class="px-3 py-2 text-right whitespace-nowrap tabular-nums">
            {{ ms(row.elapsed_ms) }}
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>
