<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import { useRoute, useRouter, type LocationQuery } from 'vue-router'
import { listLookups } from '@/api/admin'
import { toDisplayError, type DisplayError } from '@/api/http'
import LookupRowsTable from '@/components/LookupRowsTable.vue'
import PageTitle from '@/components/PageTitle.vue'
import Pager from '@/components/Pager.vue'
import StatusBanner from '@/components/StatusBanner.vue'
import type { LookupRow, PageResponse } from '@/types/ledger'
import { OVERALL_CODES } from '@/utils/status'

const route = useRoute()
const router = useRouter()

const SOURCES = ['FRONT', 'ADMIN', 'BATCH'] as const

const one = (v: LocationQuery[string] | undefined): string =>
  Array.isArray(v) ? (v[0] ?? '') : (v ?? '')

/** 필터는 URL 쿼리에 둔다(새로고침·공유해도 같은 목록). */
const form = reactive({ status: '', source: '', from: '', to: '', q: '' })
const page = ref<PageResponse<LookupRow> | null>(null)
const loading = ref(false)
const error = ref<DisplayError | null>(null)

function syncForm(query: LocationQuery) {
  form.status = one(query.status)
  form.source = one(query.source)
  form.from = one(query.from)
  form.to = one(query.to)
  form.q = one(query.q)
}

async function load(query: LocationQuery) {
  loading.value = true
  error.value = null
  try {
    const p = Number(one(query.page) || '0')
    page.value = await listLookups({
      status: one(query.status) || undefined,
      source: one(query.source) || undefined,
      from: one(query.from) || undefined,
      to: one(query.to) || undefined,
      q: one(query.q) || undefined,
      page: Number.isInteger(p) && p >= 0 ? p : 0,
      size: 20,
    })
  } catch (e) {
    error.value = toDisplayError(e)
  } finally {
    loading.value = false
  }
}

function pushQuery(pageNo: number) {
  const query: Record<string, string> = {}
  for (const [k, v] of Object.entries(form)) if (v.trim()) query[k] = v.trim()
  if (pageNo > 0) query.page = String(pageNo)
  void router.push({ path: '/admin/lookups', query })
}

function resetFilters() {
  form.status = ''
  form.source = ''
  form.from = ''
  form.to = ''
  form.q = ''
  pushQuery(0)
}

watch(
  () => route.query,
  (q) => {
    syncForm(q)
    void load(q)
  },
  { immediate: true },
)
</script>

<template>
  <div>
    <PageTitle
      area="백오피스"
      title="수집 이력"
      description="모든 조회 요청과 결과 상태를 최신순으로 봅니다."
    />

    <form
      class="mb-4 grid gap-3 rounded-xl border border-slate-200 bg-white p-4 shadow-sm sm:grid-cols-2 lg:grid-cols-6"
      @submit.prevent="pushQuery(0)"
    >
      <div>
        <label for="f-status" class="block text-xs font-medium text-slate-600">상태</label>
        <select
          id="f-status"
          v-model="form.status"
          class="mt-1 w-full rounded-md border border-slate-300 px-2 py-2 text-sm"
        >
          <option value="">전체</option>
          <option v-for="c in OVERALL_CODES" :key="c" :value="c">{{ c }}</option>
        </select>
      </div>
      <div>
        <label for="f-source" class="block text-xs font-medium text-slate-600">source</label>
        <select
          id="f-source"
          v-model="form.source"
          class="mt-1 w-full rounded-md border border-slate-300 px-2 py-2 text-sm"
        >
          <option value="">전체</option>
          <option v-for="s in SOURCES" :key="s" :value="s">{{ s }}</option>
        </select>
      </div>
      <div>
        <label for="f-from" class="block text-xs font-medium text-slate-600">시작일</label>
        <input
          id="f-from"
          v-model="form.from"
          type="date"
          class="mt-1 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
        />
      </div>
      <div>
        <label for="f-to" class="block text-xs font-medium text-slate-600">종료일(포함)</label>
        <input
          id="f-to"
          v-model="form.to"
          type="date"
          class="mt-1 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
        />
      </div>
      <div class="sm:col-span-2 lg:col-span-2">
        <label for="f-q" class="block text-xs font-medium text-slate-600">검색어</label>
        <input
          id="f-q"
          v-model="form.q"
          type="search"
          placeholder="주소, PNU, request_id"
          class="mt-1 w-full rounded-md border border-slate-300 px-3 py-1.5 text-sm"
        />
      </div>
      <div class="flex gap-2 sm:col-span-2 lg:col-span-6">
        <button
          type="submit"
          class="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-700 disabled:opacity-50"
          :disabled="loading"
        >
          조회
        </button>
        <button
          type="button"
          class="rounded-md border border-slate-300 px-4 py-2 text-sm hover:bg-slate-50"
          @click="resetFilters"
        >
          초기화
        </button>
      </div>
    </form>

    <StatusBanner
      v-if="error"
      class="mb-4"
      :code="error.code"
      :message="error.message"
      :request-id="error.requestId"
    />

    <div class="space-y-3" :aria-busy="loading">
      <LookupRowsTable :rows="page?.items ?? []" />
      <Pager
        v-if="page"
        :page="page.page"
        :total-pages="page.total_pages"
        :total-elements="page.total_elements"
        :disabled="loading"
        @change="pushQuery"
      />
    </div>
  </div>
</template>
