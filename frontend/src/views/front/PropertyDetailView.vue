<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { deleteProperty, getProperty, updateProperty } from '@/api/property'
import { toDisplayError, type DisplayError } from '@/api/http'
import { useLookup } from '@/composables/useLookup'
import LookupResultPanel from '@/components/LookupResultPanel.vue'
import PageTitle from '@/components/PageTitle.vue'
import PropertyForm from '@/components/PropertyForm.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import StatusBanner from '@/components/StatusBanner.vue'
import type { PropertyDetail, PropertyInput } from '@/types/ledger'
import { dateTime, isBlank, text } from '@/utils/format'

const props = defineProps<{ id: string }>()
const router = useRouter()

const propertyId = computed(() => {
  const n = Number(props.id)
  return Number.isInteger(n) && n > 0 ? n : null
})

const detail = ref<PropertyDetail | null>(null)
const loading = ref(false)
const loadError = ref<DisplayError | null>(null)
const editing = ref(false)
const saving = ref(false)
const saveError = ref<DisplayError | null>(null)
const notice = ref<string | null>(null)

// 매물에서 시작한 조회는 propertyId를 함께 보낸다(후보 선택 시에도 유지, 계획서 6.6).
const state = useLookup({ propertyId: () => propertyId.value })

async function load() {
  if (propertyId.value === null) {
    loadError.value = {
      code: 'INVALID_INPUT',
      message: '매물 번호가 올바르지 않습니다.',
      requestId: null,
    }
    return
  }
  loading.value = true
  loadError.value = null
  try {
    detail.value = await getProperty(propertyId.value)
  } catch (e) {
    loadError.value = toDisplayError(e)
  } finally {
    loading.value = false
  }
}

async function runLookup() {
  if (!detail.value) return
  await state.lookup(detail.value.property.address)
}

// 조회(또는 후보 선택 후 조회)가 끝나면 확정 PNU·주소 반영과 이력 추가를 보려고 매물을 다시 읽는다.
watch(
  () => state.result.value,
  (r) => {
    if (r && r.status.code !== 'NEED_SELECTION') void load()
  },
)

async function onSave(input: PropertyInput) {
  if (propertyId.value === null) return
  saving.value = true
  saveError.value = null
  try {
    await updateProperty(propertyId.value, input)
    editing.value = false
    notice.value = '매물 정보를 수정했습니다.'
    await load()
  } catch (e) {
    saveError.value = toDisplayError(e)
  } finally {
    saving.value = false
  }
}

async function onDelete() {
  if (!detail.value || propertyId.value === null) return
  if (!window.confirm(`매물 "${detail.value.property.name}"을(를) 삭제할까요? 되돌릴 수 없습니다.`))
    return
  try {
    await deleteProperty(propertyId.value)
    await router.push('/properties')
  } catch (e) {
    saveError.value = toDisplayError(e)
  }
}

/** 집합건물인데 동·호가 비어 있으면 안내만 띄운다(계획서 6.6). */
const showDongHoHint = computed(() => {
  const p = detail.value?.property
  if (!p || !isBlank(p.dong_ho)) return false
  const r = state.result.value
  if (!r) return false
  const apt =
    r.resolved?.is_apartment_complex === '1' ||
    r.building?.summary?.regstr_gb === '집합' ||
    (r.candidates ?? []).some((c) => c.is_apartment_complex === '1')
  return apt
})

watch(
  () => props.id,
  () => {
    state.reset()
    editing.value = false
    notice.value = null
    void load()
  },
  { immediate: true },
)
</script>

<template>
  <div>
    <PageTitle
      area="프론트오피스 · 매물"
      :title="detail?.property.name ?? '매물 상세'"
      description="매물 주소로 공적장부를 조회하면 이력에 저장되고 확정된 PNU·주소가 매물에 반영됩니다."
    >
      <RouterLink to="/properties" class="text-sm text-slate-600 hover:underline"
        >목록으로</RouterLink
      >
    </PageTitle>

    <StatusBanner
      v-if="loadError"
      :code="loadError.code"
      :message="loadError.message"
      :request-id="loadError.requestId"
      :title="loadError.code === 'NOT_FOUND' ? '매물을 찾지 못했습니다' : null"
    />
    <p v-else-if="loading && !detail" class="text-sm text-slate-500">불러오는 중...</p>

    <template v-if="detail">
      <div class="grid gap-6 lg:grid-cols-[1fr_22rem]">
        <section
          aria-labelledby="property-info-heading"
          class="rounded-xl border border-slate-200 bg-white p-4 shadow-sm"
        >
          <div class="mb-3 flex flex-wrap items-center justify-between gap-2">
            <h2 id="property-info-heading" class="text-base font-semibold">매물 정보</h2>
            <div class="flex gap-2">
              <button
                type="button"
                class="rounded-md border border-slate-300 px-3 py-1.5 text-xs font-medium hover:bg-slate-50"
                :aria-expanded="editing"
                @click="editing = !editing"
              >
                {{ editing ? '수정 취소' : '수정' }}
              </button>
              <button
                type="button"
                class="rounded-md border border-rose-300 px-3 py-1.5 text-xs font-medium text-rose-700 hover:bg-rose-50"
                @click="onDelete"
              >
                삭제
              </button>
            </div>
          </div>
          <p v-if="notice" role="status" aria-live="polite" class="mb-2 text-sm text-emerald-700">
            {{ notice }}
          </p>
          <PropertyForm
            v-if="editing"
            :initial="detail.property"
            :saving="saving"
            submit-label="저장"
            id-prefix="edit"
            @submit="onSave"
          />
          <dl v-else class="grid gap-x-4 text-sm sm:grid-cols-2">
            <div class="grid grid-cols-[6rem_1fr] gap-2 border-b border-slate-100 py-1.5">
              <dt class="text-slate-500">주소 입력값</dt>
              <dd class="break-words">{{ detail.property.address }}</dd>
            </div>
            <div class="grid grid-cols-[6rem_1fr] gap-2 border-b border-slate-100 py-1.5">
              <dt class="text-slate-500">동·호</dt>
              <dd>{{ text(detail.property.dong_ho) }}</dd>
            </div>
            <div class="grid grid-cols-[6rem_1fr] gap-2 border-b border-slate-100 py-1.5">
              <dt class="text-slate-500">도로명주소</dt>
              <dd class="break-words">{{ text(detail.property.road_address) }}</dd>
            </div>
            <div class="grid grid-cols-[6rem_1fr] gap-2 border-b border-slate-100 py-1.5">
              <dt class="text-slate-500">지번주소</dt>
              <dd class="break-words">{{ text(detail.property.jibun_address) }}</dd>
            </div>
            <div class="grid grid-cols-[6rem_1fr] gap-2 border-b border-slate-100 py-1.5">
              <dt class="text-slate-500">PNU</dt>
              <dd class="font-mono">{{ text(detail.property.pnu) }}</dd>
            </div>
            <div class="grid grid-cols-[6rem_1fr] gap-2 border-b border-slate-100 py-1.5">
              <dt class="text-slate-500">수정 시각</dt>
              <dd class="tabular-nums">{{ dateTime(detail.property.updated_at) }}</dd>
            </div>
            <div class="grid grid-cols-[6rem_1fr] gap-2 py-1.5 sm:col-span-2">
              <dt class="text-slate-500">메모</dt>
              <dd class="break-words whitespace-pre-line">{{ text(detail.property.memo) }}</dd>
            </div>
          </dl>
          <StatusBanner
            v-if="saveError"
            class="mt-3"
            :code="saveError.code"
            :message="saveError.message"
            :request-id="saveError.requestId"
          />
        </section>

        <section
          aria-labelledby="property-lookup-heading"
          class="h-fit rounded-xl border border-slate-200 bg-white p-4 shadow-sm"
        >
          <h2 id="property-lookup-heading" class="text-base font-semibold">공적장부 조회</h2>
          <p class="mt-1 text-sm text-slate-600">
            매물 주소로 주소 확정, 건축물대장, 토지이용계획을 조회합니다.
          </p>
          <button
            type="button"
            class="mt-3 w-full rounded-lg bg-slate-900 px-4 py-2.5 font-medium text-white hover:bg-slate-700 disabled:cursor-wait disabled:bg-slate-500"
            :disabled="state.loading.value"
            @click="runLookup"
          >
            {{ state.loading.value ? '조회 중...' : '공적장부 조회' }}
          </button>
        </section>
      </div>

      <div class="mt-6">
        <p
          v-if="showDongHoHint"
          role="note"
          class="mb-4 rounded-lg border border-sky-200 bg-sky-50 px-4 py-2.5 text-sm text-sky-900"
        >
          동·호를 입력하면 대상 확인에 도움이 됩니다.
        </p>
        <LookupResultPanel :state="state" />
      </div>

      <section aria-labelledby="recent-lookups-heading" class="mt-8">
        <h2 id="recent-lookups-heading" class="mb-2 text-base font-semibold">최근 조회 이력</h2>
        <div class="overflow-x-auto rounded-lg border border-slate-200 bg-white">
          <table class="w-full min-w-[36rem] text-left text-sm">
            <caption class="sr-only">
              이 매물의 최근 조회 이력
            </caption>
            <thead class="bg-slate-50 text-xs text-slate-500">
              <tr>
                <th scope="col" class="px-3 py-2 font-medium">시각</th>
                <th scope="col" class="px-3 py-2 font-medium">상태</th>
                <th scope="col" class="px-3 py-2 font-medium">PNU</th>
                <th scope="col" class="px-3 py-2 text-right font-medium">상세</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr v-if="detail.recent_lookups.length === 0">
                <td colspan="4" class="px-3 py-6 text-center text-slate-500">
                  아직 조회 이력이 없습니다.
                </td>
              </tr>
              <tr v-for="row in detail.recent_lookups" :key="row.id">
                <td class="px-3 py-2 whitespace-nowrap tabular-nums">
                  {{ dateTime(row.checked_at) }}
                </td>
                <td class="px-3 py-2"><StatusBadge :value="row.status_code" /></td>
                <td class="px-3 py-2 font-mono text-xs">{{ text(row.selected_pnu) }}</td>
                <td class="px-3 py-2 text-right">
                  <RouterLink
                    :to="`/admin/lookups/${row.id}`"
                    class="text-xs font-medium hover:underline"
                  >
                    이력 상세
                  </RouterLink>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </template>
  </div>
</template>
