<script setup lang="ts">
import type { ApiStatus } from '@/types/ledger'
import { dateTime, ms, text } from '@/utils/format'
import { API_SERVICE_LABEL } from '@/utils/status'
import StatusBadge from './StatusBadge.vue'

defineProps<{ status: ApiStatus; errorCount?: number | null }>()
</script>

<template>
  <article class="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
    <header class="flex items-start justify-between gap-2">
      <div>
        <h3 class="font-semibold text-slate-900">
          {{ API_SERVICE_LABEL[status.service] ?? status.service }}
        </h3>
        <p class="font-mono text-xs text-slate-500">{{ status.service }}</p>
      </div>
      <StatusBadge :value="status.status" />
    </header>
    <dl class="mt-3 grid grid-cols-[5.5rem_1fr] gap-y-1 text-sm">
      <dt class="text-slate-500">지연</dt>
      <dd class="tabular-nums">{{ ms(status.latency_ms) }}</dd>
      <dt class="text-slate-500">결과 코드</dt>
      <dd class="font-mono">{{ text(status.result_code) }}</dd>
      <dt class="text-slate-500">점검 시각</dt>
      <dd class="tabular-nums">{{ dateTime(status.checked_at) }}</dd>
      <template v-if="errorCount !== undefined && errorCount !== null">
        <dt class="text-slate-500">오류 건수</dt>
        <dd class="tabular-nums">{{ errorCount.toLocaleString('ko-KR') }}건</dd>
      </template>
    </dl>
    <p v-if="status.message" class="mt-2 text-xs break-words text-slate-600">
      {{ status.message }}
    </p>
  </article>
</template>
