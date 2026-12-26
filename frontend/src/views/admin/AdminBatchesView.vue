<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { getBatch, listBatches, runBatch } from '@/api/admin'
import { toDisplayError, type DisplayError } from '@/api/http'
import AdminTokenInput from '@/components/AdminTokenInput.vue'
import PageTitle from '@/components/PageTitle.vue'
import Pager from '@/components/Pager.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import StatusBanner from '@/components/StatusBanner.vue'
import { adminToken } from '@/stores/adminToken'
import type { BatchJob, BatchJobDetail, PageResponse } from '@/types/ledger'
import { dateTime, ms, text } from '@/utils/format'

const POLL_MS = 3000
const JOB_LABEL: Record<string, string> = { PROPERTY_REVERIFY: '매물 재검증' }

const page = ref<PageResponse<BatchJob> | null>(null)
const pageNo = ref(0)
const loading = ref(false)
const running = ref(false)
const error = ref<DisplayError | null>(null)
const notice = ref<string | null>(null)

const expanded = ref<number | null>(null)
const details = reactive(new Map<number, BatchJobDetail>())
const detailError = ref<DisplayError | null>(null)
const detailLoading = ref<number | null>(null)

let pollTimer: ReturnType<typeof setTimeout> | undefined

const hasActive = computed(() =>
  (page.value?.items ?? []).some((b) => b.status === 'QUEUED' || b.status === 'RUNNING'),
)

async function load(silent = false) {
  if (!silent) loading.value = true
  if (!silent) error.value = null
  try {
    page.value = await listBatches(pageNo.value, 20)
    if (expanded.value !== null) await loadDetail(expanded.value, true)
  } catch (e) {
    error.value = toDisplayError(e)
  } finally {
    loading.value = false
    schedulePoll()
  }
}

/** 대기·실행 중 배치가 있으면 3초마다 목록을 다시 읽는다. */
function schedulePoll() {
  clearTimeout(pollTimer)
  if (hasActive.value) pollTimer = setTimeout(() => void load(true), POLL_MS)
}

async function loadDetail(id: number, silent = false) {
  if (!silent) detailLoading.value = id
  detailError.value = null
  try {
    details.set(id, await getBatch(id))
  } catch (e) {
    detailError.value = toDisplayError(e)
  } finally {
    detailLoading.value = null
  }
}

async function toggle(id: number) {
  if (expanded.value === id) {
    expanded.value = null
    return
  }
  expanded.value = id
  await loadDetail(id)
}

async function run() {
  notice.value = null
  error.value = null
  if (!adminToken.value.trim()) {
    error.value = {
      code: 'FORBIDDEN',
      message: '배치 실행은 관리자 토큰이 있어야 합니다.',
      requestId: null,
    }
    return
  }
  running.value = true
  try {
    const job = await runBatch(adminToken.value.trim(), 'PROPERTY_REVERIFY')
    notice.value = `배치 #${job.id}을(를) 접수했습니다(${job.status}). 완료되면 목록이 자동으로 갱신됩니다.`
    pageNo.value = 0
    await load()
  } catch (e) {
    error.value = toDisplayError(e)
  } finally {
    running.value = false
  }
}

function goPage(p: number) {
  pageNo.value = p
  expanded.value = null
  void load()
}

onMounted(() => void load())
onBeforeUnmount(() => clearTimeout(pollTimer))
// Phase 2: 배치 항목별 변경 감지(직전 스냅샷 대비 바뀐 필드) 결과를 펼친 행에 표시하는 자리.
</script>

<template>
  <div>
    <PageTitle
      area="백오피스"
      title="배치"
      description="저장된 매물을 순서대로 재조회해 이력을 쌓습니다. 매일 07:00 정기 실행되며, 수동 실행은 관리자 토큰이 필요합니다."
    />

    <div
      class="mb-4 flex flex-wrap items-end justify-between gap-4 rounded-xl border border-slate-200 bg-white p-4 shadow-sm"
    >
      <AdminTokenInput id="batch-token" />
      <div class="flex gap-2">
        <button
          type="button"
          class="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm hover:bg-slate-50 disabled:opacity-50"
          :disabled="loading"
          @click="load()"
        >
          새로고침
        </button>
        <button
          type="button"
          class="rounded-md bg-slate-900 px-4 py-1.5 text-sm font-medium text-white hover:bg-slate-700 disabled:cursor-wait disabled:opacity-50"
          :disabled="running"
          @click="run"
        >
          {{ running ? '요청 중...' : '매물 재검증 실행' }}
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

    <div class="overflow-x-auto rounded-lg border border-slate-200 bg-white">
      <table class="w-full min-w-[46rem] text-left text-sm">
        <caption class="sr-only">
          배치 목록
        </caption>
        <thead class="bg-slate-50 text-xs text-slate-500">
          <tr>
            <th scope="col" class="w-10 px-3 py-2"><span class="sr-only">펼치기</span></th>
            <th scope="col" class="px-3 py-2 font-medium">시각</th>
            <th scope="col" class="px-3 py-2 font-medium">종류</th>
            <th scope="col" class="px-3 py-2 font-medium">실행</th>
            <th scope="col" class="px-3 py-2 font-medium">상태</th>
            <th scope="col" class="px-3 py-2 text-right font-medium">대상</th>
            <th scope="col" class="px-3 py-2 text-right font-medium">성공</th>
            <th scope="col" class="px-3 py-2 text-right font-medium">실패</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-slate-100">
          <tr v-if="page && page.items.length === 0">
            <td colspan="8" class="px-3 py-6 text-center text-slate-500">실행 기록이 없습니다.</td>
          </tr>
          <template v-for="b in page?.items ?? []" :key="b.id">
            <tr class="hover:bg-slate-50">
              <td class="px-3 py-2">
                <button
                  type="button"
                  class="rounded px-1.5 text-slate-500 hover:bg-slate-100 focus:outline-none focus-visible:ring-2 focus-visible:ring-slate-400"
                  :aria-expanded="expanded === b.id"
                  :aria-controls="`batch-items-${b.id}`"
                  :aria-label="`배치 #${b.id} 항목 ${expanded === b.id ? '접기' : '펼치기'}`"
                  @click="toggle(b.id)"
                >
                  <span
                    aria-hidden="true"
                    class="inline-block transition"
                    :class="expanded === b.id ? 'rotate-90' : ''"
                    >&rsaquo;</span
                  >
                </button>
              </td>
              <td class="px-3 py-2 whitespace-nowrap tabular-nums">
                {{ dateTime(b.started_at ?? b.created_at) }}
              </td>
              <td class="px-3 py-2">{{ JOB_LABEL[b.job_type] ?? b.job_type }}</td>
              <td class="px-3 py-2 text-xs">{{ text(b.trigger_type) }}</td>
              <td class="px-3 py-2"><StatusBadge :value="b.status" /></td>
              <td class="px-3 py-2 text-right tabular-nums">{{ text(b.target_count) }}</td>
              <td class="px-3 py-2 text-right tabular-nums">{{ text(b.success_count) }}</td>
              <td class="px-3 py-2 text-right tabular-nums">{{ text(b.failure_count) }}</td>
            </tr>
            <tr v-if="expanded === b.id" :id="`batch-items-${b.id}`">
              <td colspan="8" class="bg-slate-50 px-4 py-3">
                <p v-if="b.message" class="mb-2 text-xs text-slate-600">{{ b.message }}</p>
                <p v-if="detailLoading === b.id" class="text-sm text-slate-500">
                  항목을 불러오는 중...
                </p>
                <StatusBanner
                  v-else-if="detailError"
                  :code="detailError.code"
                  :message="detailError.message"
                  :request-id="detailError.requestId"
                />
                <table v-else-if="details.get(b.id)" class="w-full text-left text-sm">
                  <caption class="sr-only">
                    배치 #{{
                      b.id
                    }}
                    항목별 결과
                  </caption>
                  <thead class="text-xs text-slate-500">
                    <tr>
                      <th scope="col" class="px-2 py-1 font-medium">#</th>
                      <th scope="col" class="px-2 py-1 font-medium">매물명</th>
                      <th scope="col" class="px-2 py-1 font-medium">결과</th>
                      <th scope="col" class="px-2 py-1 font-medium">메시지</th>
                      <th scope="col" class="px-2 py-1 text-right font-medium">ms</th>
                      <th scope="col" class="px-2 py-1 font-medium">이력</th>
                    </tr>
                  </thead>
                  <tbody class="divide-y divide-slate-200">
                    <tr v-if="details.get(b.id)!.items.length === 0">
                      <td colspan="6" class="px-2 py-3 text-center text-slate-500">
                        항목이 없습니다.
                      </td>
                    </tr>
                    <tr v-for="item in details.get(b.id)!.items" :key="item.seq">
                      <td class="px-2 py-1 tabular-nums">{{ item.seq }}</td>
                      <td class="px-2 py-1">
                        <RouterLink
                          v-if="item.property_id"
                          :to="`/properties/${item.property_id}`"
                          class="hover:underline"
                        >
                          {{ text(item.property_name) }}
                        </RouterLink>
                        <span v-else>{{ text(item.property_name) }}</span>
                      </td>
                      <td class="px-2 py-1"><StatusBadge :value="item.status" /></td>
                      <td class="max-w-[22rem] px-2 py-1 text-xs break-words">
                        {{ text(item.message) }}
                      </td>
                      <td class="px-2 py-1 text-right tabular-nums">{{ ms(item.elapsed_ms) }}</td>
                      <td class="px-2 py-1">
                        <RouterLink
                          v-if="item.lookup_history_id"
                          :to="`/admin/lookups/${item.lookup_history_id}`"
                          class="text-xs font-medium hover:underline"
                        >
                          이력 #{{ item.lookup_history_id }}
                        </RouterLink>
                        <span v-else class="text-slate-400">—</span>
                      </td>
                    </tr>
                  </tbody>
                </table>
              </td>
            </tr>
          </template>
        </tbody>
      </table>
    </div>
    <Pager
      v-if="page"
      class="mt-3"
      :page="page.page"
      :total-pages="page.total_pages"
      :total-elements="page.total_elements"
      :disabled="loading"
      @change="goPage"
    />
  </div>
</template>
