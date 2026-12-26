<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { getLookup } from '@/api/admin'
import { toDisplayError, type DisplayError } from '@/api/http'
import CardShell from '@/components/CardShell.vue'
import PageTitle from '@/components/PageTitle.vue'
import RawJsonAccordion from '@/components/RawJsonAccordion.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import StatusBanner from '@/components/StatusBanner.vue'
import type { LookupDetail } from '@/types/ledger'
import { SUMMARY_FIELDS } from '@/utils/buildingFields'
import { dateTime, ms, num, text } from '@/utils/format'
import { API_SERVICE_LABEL, SERVICE_STATUS_LABEL } from '@/utils/status'

const props = defineProps<{ id: string }>()

const detail = ref<LookupDetail | null>(null)
const loading = ref(false)
const error = ref<DisplayError | null>(null)

async function load() {
  const id = Number(props.id)
  if (!Number.isInteger(id) || id <= 0) {
    error.value = {
      code: 'INVALID_INPUT',
      message: '이력 번호가 올바르지 않습니다.',
      requestId: null,
    }
    return
  }
  loading.value = true
  error.value = null
  try {
    detail.value = await getLookup(id)
  } catch (e) {
    error.value = toDisplayError(e)
  } finally {
    loading.value = false
  }
}

watch(() => props.id, load, { immediate: true })

const resolvedRows = computed(() => {
  const d = detail.value
  if (!d) return []
  return [
    { label: '검색어', value: text(d.query_text) },
    { label: '조회 유형', value: text(d.query_type) },
    { label: '도로명주소', value: text(d.road_address) },
    { label: '지번주소', value: text(d.jibun_address) },
    { label: '건물명', value: text(d.building_name) },
    { label: '우편번호', value: text(d.zip_code) },
    { label: '법정동코드', value: text(d.adm_cd), mono: true },
    { label: '시군구·법정동', value: `${text(d.sigungu_cd)} · ${text(d.bjdong_cd)}`, mono: true },
    { label: '대지구분', value: text(d.plat_gb_cd), mono: true },
    { label: '번·지', value: `${text(d.bun)}-${text(d.ji)}`, mono: true },
    { label: 'PNU', value: text(d.selected_pnu), mono: true },
    { label: '공동주택 여부', value: text(d.is_apartment_complex) },
    { label: 'source', value: text(d.source) },
    { label: '매물', value: d.property_id ? `#${d.property_id}` : text(null) },
    { label: '응답 시간', value: ms(d.elapsed_ms) },
    {
      label: '저장 상태',
      value: d.storage_ok === null ? text(null) : d.storage_ok ? '정상' : '일부 실패',
    },
  ]
})

const buildingSummaryRows = computed(() => {
  const s = detail.value?.building?.summary
  if (!s) return []
  return SUMMARY_FIELDS.filter((f) => f.key in s).map((f) => ({
    label: f.label,
    value: f.format(s[f.key]),
  }))
})
</script>

<template>
  <div>
    <PageTitle
      area="백오피스 · 수집 이력"
      :title="detail ? `이력 #${detail.id}` : '수집 이력 상세'"
      :description="
        detail ? `${dateTime(detail.checked_at)} · request_id ${detail.request_id}` : null
      "
    >
      <RouterLink to="/admin/lookups" class="text-sm text-slate-600 hover:underline"
        >목록으로</RouterLink
      >
    </PageTitle>

    <StatusBanner
      v-if="error"
      :code="error.code"
      :message="error.message"
      :request-id="error.requestId"
      :title="error.code === 'NOT_FOUND' ? '이력을 찾지 못했습니다' : null"
    />
    <p v-else-if="loading && !detail" class="text-sm text-slate-500">불러오는 중...</p>

    <div v-if="detail" class="space-y-6">
      <StatusBanner
        :code="detail.status_code"
        :message="detail.status_message"
        :request-id="detail.request_id"
        show-request-id
      />

      <div class="grid gap-4 md:grid-cols-2">
        <CardShell title="확정 정보">
          <dl class="divide-y divide-slate-100">
            <div
              v-for="row in resolvedRows"
              :key="row.label"
              class="grid grid-cols-[7.5rem_1fr] gap-2 py-1.5"
            >
              <dt class="text-slate-500">{{ row.label }}</dt>
              <dd class="break-words" :class="row.mono ? 'font-mono' : ''">{{ row.value }}</dd>
            </div>
          </dl>
          <p v-if="detail.property_id" class="mt-2">
            <RouterLink
              :to="`/properties/${detail.property_id}`"
              class="text-xs font-medium hover:underline"
            >
              매물 상세 보기
            </RouterLink>
          </p>
        </CardShell>

        <CardShell title="건축물대장 대조 결과">
          <template #actions>
            <StatusBadge
              :value="detail.building?.status ?? detail.building_status"
              :label="
                SERVICE_STATUS_LABEL[detail.building?.status ?? detail.building_status ?? ''] ??
                null
              "
            />
          </template>
          <template v-if="detail.building">
            <p class="text-sm">
              요약 기준 {{ text(detail.building.summary_basis) }} · 제외(대상 불일치)
              <strong class="tabular-nums">{{ detail.building.excluded_count }}</strong>건
            </p>
            <p v-if="detail.building.message" class="mt-1 text-sm text-slate-600">
              {{ detail.building.message }}
            </p>
            <dl v-if="buildingSummaryRows.length" class="mt-3 grid gap-x-4 sm:grid-cols-2">
              <div
                v-for="row in buildingSummaryRows"
                :key="row.label"
                class="grid grid-cols-[7rem_1fr] gap-2 border-b border-slate-100 py-1"
              >
                <dt class="text-slate-500">{{ row.label }}</dt>
                <dd class="break-words">{{ row.value }}</dd>
              </div>
            </dl>
            <div v-if="detail.building.titles.length" class="mt-3 overflow-x-auto">
              <table class="w-full min-w-[32rem] text-left text-sm">
                <caption class="sr-only">
                  총괄표제부·표제부 저장 항목
                </caption>
                <thead class="bg-slate-50 text-xs text-slate-500">
                  <tr>
                    <th scope="col" class="px-2 py-1.5 font-medium">구분</th>
                    <th scope="col" class="px-2 py-1.5 font-medium">동명</th>
                    <th scope="col" class="px-2 py-1.5 font-medium">주용도</th>
                    <th scope="col" class="px-2 py-1.5 text-right font-medium">연면적</th>
                    <th scope="col" class="px-2 py-1.5 font-medium">사용승인일</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                  <tr v-for="(t, i) in detail.building.titles" :key="i">
                    <td class="px-2 py-1.5 text-xs">
                      {{ t.kind === 'RECAP' ? '총괄표제부' : '표제부' }}
                    </td>
                    <td class="px-2 py-1.5">{{ text(t.dong_nm ?? t.bld_nm) }}</td>
                    <td class="px-2 py-1.5">{{ text(t.main_purps) }}</td>
                    <td class="px-2 py-1.5 text-right tabular-nums">{{ num(t.tot_area, '㎡') }}</td>
                    <td class="px-2 py-1.5">{{ text(t.use_apr_day) }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </template>
          <p v-else class="text-sm text-slate-500">저장된 건축물대장 스냅샷이 없습니다.</p>
        </CardShell>

        <CardShell title="토지이용계획">
          <template #actions>
            <StatusBadge
              :value="detail.land_use?.status ?? detail.land_use_status"
              :label="
                SERVICE_STATUS_LABEL[detail.land_use?.status ?? detail.land_use_status ?? ''] ??
                null
              "
            />
          </template>
          <template v-if="detail.land_use">
            <p class="text-sm">
              대표 용도지역
              {{
                detail.land_use.representative.length
                  ? detail.land_use.representative.join(', ')
                  : '—'
              }}
              · 기준일 {{ text(detail.land_use.updated_at) }}
            </p>
            <p v-if="detail.land_use.message" class="mt-1 text-sm text-slate-600">
              {{ detail.land_use.message }}
            </p>
            <div v-if="detail.land_use.items.length" class="mt-3 overflow-x-auto">
              <table class="w-full min-w-[26rem] text-left text-sm">
                <caption class="sr-only">
                  토지이용계획 저장 항목
                </caption>
                <thead class="bg-slate-50 text-xs text-slate-500">
                  <tr>
                    <th scope="col" class="px-2 py-1.5 font-medium">구분</th>
                    <th scope="col" class="px-2 py-1.5 font-medium">명칭</th>
                    <th scope="col" class="px-2 py-1.5 font-medium">코드</th>
                    <th scope="col" class="px-2 py-1.5 font-medium">기준일</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                  <tr v-for="item in detail.land_use.items" :key="item.seq">
                    <td class="px-2 py-1.5">{{ text(item.cnflc) }}</td>
                    <td class="px-2 py-1.5">{{ text(item.name) }}</td>
                    <td class="px-2 py-1.5 font-mono text-xs">{{ text(item.code) }}</td>
                    <td class="px-2 py-1.5 tabular-nums">{{ text(item.updated) }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </template>
          <p v-else class="text-sm text-slate-500">저장된 토지이용계획 스냅샷이 없습니다.</p>
        </CardShell>

        <CardShell :title="`주소 후보 ${detail.candidates.length}건`">
          <p v-if="detail.candidates.length === 0" class="text-sm text-slate-500">
            저장된 후보가 없습니다.
          </p>
          <ol v-else class="space-y-2">
            <li
              v-for="c in detail.candidates"
              :key="c.seq"
              class="rounded-md border border-slate-100 px-3 py-2"
            >
              <p class="font-medium">{{ c.seq }}. {{ text(c.road_address) }}</p>
              <p class="text-slate-600">{{ text(c.jibun_address) }}</p>
              <p class="text-xs text-slate-500">
                건물명 {{ text(c.building_name) }} · 우편번호 {{ text(c.zip_code) }} ·
                <span class="font-mono">PNU {{ text(c.pnu) }}</span>
              </p>
            </li>
          </ol>
        </CardShell>
      </div>

      <section aria-labelledby="api-calls-heading">
        <h2 id="api-calls-heading" class="mb-2 text-base font-semibold">외부 호출 로그</h2>
        <div class="overflow-x-auto rounded-lg border border-slate-200 bg-white">
          <table class="w-full min-w-[44rem] text-left text-sm">
            <caption class="sr-only">
              api_call_log
            </caption>
            <thead class="bg-slate-50 text-xs text-slate-500">
              <tr>
                <th scope="col" class="px-3 py-2 font-medium">서비스</th>
                <th scope="col" class="px-3 py-2 font-medium">오퍼레이션</th>
                <th scope="col" class="px-3 py-2 text-right font-medium">HTTP</th>
                <th scope="col" class="px-3 py-2 font-medium">결과 코드</th>
                <th scope="col" class="px-3 py-2 text-right font-medium">건수</th>
                <th scope="col" class="px-3 py-2 text-right font-medium">ms</th>
                <th scope="col" class="px-3 py-2 font-medium">오류</th>
                <th scope="col" class="px-3 py-2 font-medium">호출 시각</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr v-if="detail.api_calls.length === 0">
                <td colspan="8" class="px-3 py-6 text-center text-slate-500">
                  호출 기록이 없습니다.
                </td>
              </tr>
              <tr v-for="(c, i) in detail.api_calls" :key="i">
                <td class="px-3 py-2">{{ API_SERVICE_LABEL[c.service] ?? c.service }}</td>
                <td class="px-3 py-2 font-mono text-xs">{{ c.operation }}</td>
                <td class="px-3 py-2 text-right tabular-nums">{{ text(c.http_status) }}</td>
                <td class="px-3 py-2 font-mono text-xs">{{ text(c.result_code) }}</td>
                <td class="px-3 py-2 text-right tabular-nums">{{ text(c.item_count) }}</td>
                <td class="px-3 py-2 text-right tabular-nums">{{ text(c.elapsed_ms) }}</td>
                <td
                  class="px-3 py-2 font-mono text-xs"
                  :class="c.error_code ? 'text-rose-700' : ''"
                >
                  {{ text(c.error_code) }}
                </td>
                <td class="px-3 py-2 whitespace-nowrap tabular-nums">
                  {{ dateTime(c.called_at) }}
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <RawJsonAccordion :raw="detail.raw" :show-full="false" />
    </div>
  </div>
</template>
