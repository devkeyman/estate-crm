<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getApiStatus, probeApiStatus } from '@/api/admin'
import { toDisplayError, type DisplayError } from '@/api/http'
import AdminTokenInput from '@/components/AdminTokenInput.vue'
import ApiStatusCard from '@/components/ApiStatusCard.vue'
import PageTitle from '@/components/PageTitle.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import StatusBanner from '@/components/StatusBanner.vue'
import { adminToken } from '@/stores/adminToken'
import type { ApiStatusReport } from '@/types/ledger'
import { dateTime, ms, text } from '@/utils/format'
import { API_SERVICE_LABEL } from '@/utils/status'

const HOURS = [6, 24, 72] as const

const report = ref<ApiStatusReport | null>(null)
const hours = ref<number>(24)
const loading = ref(false)
const probing = ref(false)
const error = ref<DisplayError | null>(null)
const notice = ref<string | null>(null)

async function load() {
  loading.value = true
  error.value = null
  try {
    report.value = await getApiStatus(hours.value)
  } catch (e) {
    error.value = toDisplayError(e)
  } finally {
    loading.value = false
  }
}

async function probe() {
  notice.value = null
  error.value = null
  if (!adminToken.value.trim()) {
    error.value = {
      code: 'FORBIDDEN',
      message: '지금 점검은 관리자 토큰이 있어야 실행됩니다.',
      requestId: null,
    }
    return
  }
  probing.value = true
  try {
    report.value = await probeApiStatus(adminToken.value.trim())
    notice.value = '3개 서비스 점검을 마쳤습니다.'
  } catch (e) {
    error.value = toDisplayError(e)
  } finally {
    probing.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <PageTitle
      area="백오피스"
      title="API 상태"
      description="30분마다 서비스 3종에 표본 호출을 보내 상태를 기록합니다. 지금 점검은 외부 API 호출 한도를 쓰므로 관리자 토큰이 필요합니다."
    />

    <div
      class="mb-4 flex flex-wrap items-end justify-between gap-4 rounded-xl border border-slate-200 bg-white p-4 shadow-sm"
    >
      <AdminTokenInput id="probe-token" />
      <div class="flex flex-wrap items-end gap-2">
        <div>
          <label for="hours" class="block text-xs font-medium text-slate-600">이력 범위</label>
          <select
            id="hours"
            v-model.number="hours"
            class="mt-1 rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            @change="load"
          >
            <option v-for="h in HOURS" :key="h" :value="h">최근 {{ h }}시간</option>
          </select>
        </div>
        <button
          type="button"
          class="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm hover:bg-slate-50 disabled:opacity-50"
          :disabled="loading"
          @click="load"
        >
          새로고침
        </button>
        <button
          type="button"
          class="rounded-md bg-slate-900 px-4 py-1.5 text-sm font-medium text-white hover:bg-slate-700 disabled:cursor-wait disabled:opacity-50"
          :disabled="probing"
          @click="probe"
        >
          {{ probing ? '점검 중...' : '지금 점검' }}
        </button>
      </div>
    </div>

    <p v-if="notice" role="status" aria-live="polite" class="mb-3 text-sm text-emerald-700">
      {{ notice }}
    </p>
    <StatusBanner
      v-if="error"
      class="mb-4"
      :code="error.code"
      :message="error.message"
      :request-id="error.requestId"
    />

    <template v-if="report">
      <div class="grid gap-4 md:grid-cols-3">
        <ApiStatusCard
          v-for="s in report.latest"
          :key="s.service"
          :status="s"
          :error-count="report.error_counts[s.service] ?? 0"
        />
      </div>
      <p class="mt-2 text-xs text-slate-500">
        오류 건수는 최근 {{ hours }}시간 외부 호출 로그 기준입니다.
      </p>

      <section class="mt-8" aria-labelledby="history-heading">
        <h2 id="history-heading" class="mb-2 text-base font-semibold">
          최근 {{ hours }}시간 스냅샷
        </h2>
        <div class="overflow-x-auto rounded-lg border border-slate-200 bg-white">
          <table class="w-full min-w-[40rem] text-left text-sm">
            <caption class="sr-only">
              API 상태 스냅샷
            </caption>
            <thead class="bg-slate-50 text-xs text-slate-500">
              <tr>
                <th scope="col" class="px-3 py-2 font-medium">점검 시각</th>
                <th scope="col" class="px-3 py-2 font-medium">서비스</th>
                <th scope="col" class="px-3 py-2 font-medium">상태</th>
                <th scope="col" class="px-3 py-2 text-right font-medium">지연</th>
                <th scope="col" class="px-3 py-2 font-medium">결과 코드</th>
                <th scope="col" class="px-3 py-2 font-medium">메시지</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr v-if="report.history.length === 0">
                <td colspan="6" class="px-3 py-6 text-center text-slate-500">스냅샷이 없습니다.</td>
              </tr>
              <tr v-for="(h, i) in report.history" :key="i">
                <td class="px-3 py-2 whitespace-nowrap tabular-nums">
                  {{ dateTime(h.checked_at) }}
                </td>
                <td class="px-3 py-2">{{ API_SERVICE_LABEL[h.service] ?? h.service }}</td>
                <td class="px-3 py-2"><StatusBadge :value="h.status" /></td>
                <td class="px-3 py-2 text-right tabular-nums">{{ ms(h.latency_ms) }}</td>
                <td class="px-3 py-2 font-mono text-xs">{{ text(h.result_code) }}</td>
                <td class="max-w-[20rem] px-3 py-2 text-xs break-words text-slate-600">
                  {{ text(h.message) }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </template>
    <p v-else-if="loading" class="text-sm text-slate-500">불러오는 중...</p>
  </div>
</template>
