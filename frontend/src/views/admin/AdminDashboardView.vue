<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { getAdminSummary } from '@/api/admin'
import { toDisplayError, type DisplayError } from '@/api/http'
import ApiStatusCard from '@/components/ApiStatusCard.vue'
import LookupRowsTable from '@/components/LookupRowsTable.vue'
import PageTitle from '@/components/PageTitle.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import StatusBanner from '@/components/StatusBanner.vue'
import type { AdminSummary } from '@/types/ledger'
import { dateTime } from '@/utils/format'
import { OVERALL_CODES } from '@/utils/status'

const summary = ref<AdminSummary | null>(null)
const loading = ref(false)
const error = ref<DisplayError | null>(null)

async function load() {
  loading.value = true
  error.value = null
  try {
    summary.value = await getAdminSummary()
  } catch (e) {
    error.value = toDisplayError(e)
  } finally {
    loading.value = false
  }
}

const statusCounts = computed(() => {
  const counts = summary.value?.status_counts ?? {}
  const known = OVERALL_CODES.filter((c) => (counts[c] ?? 0) > 0).map((c) => ({
    code: c,
    n: counts[c] ?? 0,
  }))
  const extra = Object.entries(counts)
    .filter(([c, n]) => !(OVERALL_CODES as readonly string[]).includes(c) && (n ?? 0) > 0)
    .map(([c, n]) => ({ code: c, n: n ?? 0 }))
  return [...known, ...extra]
})

onMounted(load)
</script>

<template>
  <div>
    <PageTitle
      area="백오피스"
      title="대시보드"
      description="오늘 조회 현황, 최근 실패, 외부 API 상태를 한눈에 봅니다."
    >
      <button
        type="button"
        class="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm hover:bg-slate-50 disabled:opacity-50"
        :disabled="loading"
        @click="load"
      >
        {{ loading ? '불러오는 중...' : '새로고침' }}
      </button>
    </PageTitle>

    <StatusBanner
      v-if="error"
      class="mb-4"
      :code="error.code"
      :message="error.message"
      :request-id="error.requestId"
    />

    <template v-if="summary">
      <div class="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <section class="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
          <h2 class="text-xs font-medium text-slate-500">오늘 조회 수</h2>
          <p class="mt-1 text-3xl font-bold tabular-nums">
            {{ summary.today_count.toLocaleString('ko-KR') }}
          </p>
        </section>
        <section class="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
          <h2 class="text-xs font-medium text-slate-500">오늘 상태별 건수</h2>
          <ul v-if="statusCounts.length" class="mt-2 flex flex-wrap gap-1.5">
            <li v-for="item in statusCounts" :key="item.code" class="flex items-center gap-1">
              <StatusBadge :value="item.code" :label="`${item.code} ${item.n}`" />
            </li>
          </ul>
          <p v-else class="mt-2 text-sm text-slate-500">오늘 조회가 없습니다.</p>
        </section>
        <section class="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
          <h2 class="text-xs font-medium text-slate-500">최근 24시간 실패</h2>
          <p
            class="mt-1 text-3xl font-bold tabular-nums"
            :class="summary.failures_24h > 0 ? 'text-rose-700' : ''"
          >
            {{ summary.failures_24h.toLocaleString('ko-KR') }}
          </p>
        </section>
        <section class="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
          <h2 class="text-xs font-medium text-slate-500">최근 배치</h2>
          <template v-if="summary.latest_batch">
            <p class="mt-2 flex items-center gap-2">
              <StatusBadge :value="summary.latest_batch.status" />
              <span class="text-sm">{{ summary.latest_batch.job_type }}</span>
            </p>
            <p class="mt-1 text-xs text-slate-500 tabular-nums">
              {{ dateTime(summary.latest_batch.started_at ?? summary.latest_batch.created_at) }} ·
              성공 {{ summary.latest_batch.success_count ?? 0 }} / 실패
              {{ summary.latest_batch.failure_count ?? 0 }}
            </p>
          </template>
          <p v-else class="mt-2 text-sm text-slate-500">실행 기록이 없습니다.</p>
          <RouterLink
            to="/admin/batches"
            class="mt-2 inline-block text-xs font-medium hover:underline"
            >배치 화면</RouterLink
          >
        </section>
      </div>

      <section class="mt-8" aria-labelledby="dash-api-heading">
        <div class="mb-2 flex items-center justify-between">
          <h2 id="dash-api-heading" class="text-base font-semibold">외부 API 상태</h2>
          <RouterLink to="/admin/api-status" class="text-xs font-medium hover:underline"
            >자세히</RouterLink
          >
        </div>
        <div v-if="summary.api_status.length" class="grid gap-4 md:grid-cols-3">
          <ApiStatusCard v-for="s in summary.api_status" :key="s.service" :status="s" />
        </div>
        <p v-else class="text-sm text-slate-500">점검 기록이 없습니다.</p>
      </section>

      <section class="mt-8" aria-labelledby="dash-fail-heading">
        <h2 id="dash-fail-heading" class="mb-2 text-base font-semibold">최근 실패 5건</h2>
        <LookupRowsTable :rows="summary.recent_failures" compact caption="최근 실패 5건" />
      </section>

      <section class="mt-8" aria-labelledby="dash-recent-heading">
        <div class="mb-2 flex items-center justify-between">
          <h2 id="dash-recent-heading" class="text-base font-semibold">최근 수집 이력 10건</h2>
          <RouterLink to="/admin/lookups" class="text-xs font-medium hover:underline"
            >전체 이력</RouterLink
          >
        </div>
        <LookupRowsTable :rows="summary.recent" caption="최근 수집 이력 10건" />
      </section>
    </template>
    <p v-else-if="loading" class="text-sm text-slate-500">불러오는 중...</p>
  </div>
</template>
