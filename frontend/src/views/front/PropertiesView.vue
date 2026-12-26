<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { createProperty, deleteProperty, listProperties } from '@/api/property'
import { toDisplayError, type DisplayError } from '@/api/http'
import PageTitle from '@/components/PageTitle.vue'
import Pager from '@/components/Pager.vue'
import PropertyForm from '@/components/PropertyForm.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import StatusBanner from '@/components/StatusBanner.vue'
import type { PageResponse, Property, PropertyInput } from '@/types/ledger'
import { dateTime, text } from '@/utils/format'

const page = ref<PageResponse<Property> | null>(null)
const loading = ref(false)
const listError = ref<DisplayError | null>(null)
const formError = ref<DisplayError | null>(null)
const saving = ref(false)
const notice = ref<string | null>(null)
const filter = reactive({ keyword: '', page: 0 })
const formKey = ref(0)

async function load() {
  loading.value = true
  listError.value = null
  try {
    page.value = await listProperties({ page: filter.page, size: 20, keyword: filter.keyword })
  } catch (e) {
    listError.value = toDisplayError(e)
  } finally {
    loading.value = false
  }
}

function search() {
  filter.page = 0
  void load()
}

function goPage(p: number) {
  filter.page = p
  void load()
}

async function onCreate(input: PropertyInput) {
  saving.value = true
  formError.value = null
  notice.value = null
  try {
    const created = await createProperty(input)
    notice.value = `매물을 등록했습니다: ${created.name}`
    formKey.value++
    filter.page = 0
    await load()
  } catch (e) {
    formError.value = toDisplayError(e)
  } finally {
    saving.value = false
  }
}

async function onDelete(p: Property) {
  if (!window.confirm(`매물 "${p.name}"을(를) 삭제할까요? 되돌릴 수 없습니다.`)) return
  listError.value = null
  try {
    await deleteProperty(p.id)
    notice.value = `매물을 삭제했습니다: ${p.name}`
    if (page.value && page.value.items.length === 1 && filter.page > 0) filter.page--
    await load()
  } catch (e) {
    listError.value = toDisplayError(e)
  }
}

onMounted(load)
</script>

<template>
  <div>
    <PageTitle
      area="프론트오피스"
      title="매물"
      description="데모용 매물 데이터입니다. 클라이언트 CRM 본체가 아니며, 매물 상세에서 공적장부를 조회할 수 있습니다."
    />

    <div class="grid gap-6 lg:grid-cols-[1fr_22rem]">
      <section aria-labelledby="property-list-heading" class="min-w-0 space-y-3">
        <h2 id="property-list-heading" class="sr-only">매물 목록</h2>
        <form class="flex flex-wrap items-end gap-2" role="search" @submit.prevent="search">
          <div class="min-w-0 flex-1">
            <label for="property-keyword" class="block text-xs font-medium text-slate-600"
              >검색어</label
            >
            <input
              id="property-keyword"
              v-model="filter.keyword"
              type="search"
              placeholder="매물명 또는 주소"
              class="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-slate-500 focus:ring-2 focus:ring-slate-300 focus:outline-none"
            />
          </div>
          <button
            type="submit"
            class="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-700 disabled:opacity-50"
            :disabled="loading"
          >
            검색
          </button>
        </form>

        <p v-if="notice" role="status" aria-live="polite" class="text-sm text-emerald-700">
          {{ notice }}
        </p>
        <StatusBanner
          v-if="listError"
          :code="listError.code"
          :message="listError.message"
          :request-id="listError.requestId"
          :title="listError.code === 'NOT_FOUND' ? '매물을 찾지 못했습니다' : null"
        />

        <div class="overflow-x-auto rounded-lg border border-slate-200 bg-white">
          <table class="w-full min-w-[44rem] text-left text-sm">
            <caption class="sr-only">
              매물 목록
            </caption>
            <thead class="bg-slate-50 text-xs text-slate-500">
              <tr>
                <th scope="col" class="px-3 py-2 font-medium">매물명</th>
                <th scope="col" class="px-3 py-2 font-medium">주소</th>
                <th scope="col" class="px-3 py-2 font-medium">PNU</th>
                <th scope="col" class="px-3 py-2 font-medium">최근 조회</th>
                <th scope="col" class="px-3 py-2 text-right font-medium">작업</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr v-if="loading && !page">
                <td colspan="5" class="px-3 py-6 text-center text-slate-500">불러오는 중...</td>
              </tr>
              <tr v-else-if="page && page.items.length === 0">
                <td colspan="5" class="px-3 py-6 text-center text-slate-500">
                  등록된 매물이 없습니다. 오른쪽 폼에서 매물을 등록해 보세요.
                </td>
              </tr>
              <tr v-for="p in page?.items ?? []" :key="p.id" class="hover:bg-slate-50">
                <td class="px-3 py-2 font-medium">
                  <RouterLink
                    :to="`/properties/${p.id}`"
                    class="underline decoration-slate-300 underline-offset-2 hover:decoration-slate-700"
                  >
                    {{ p.name }}
                  </RouterLink>
                  <span v-if="p.dong_ho" class="ml-1 text-xs text-slate-500">{{ p.dong_ho }}</span>
                </td>
                <td class="max-w-[18rem] px-3 py-2">
                  <span class="block truncate" :title="p.address">{{ p.address }}</span>
                </td>
                <td class="px-3 py-2 font-mono text-xs">{{ text(p.pnu) }}</td>
                <td class="px-3 py-2">
                  <template v-if="p.last_lookup">
                    <StatusBadge :value="p.last_lookup.status_code" />
                    <span class="ml-1 text-xs whitespace-nowrap text-slate-500 tabular-nums">
                      {{ dateTime(p.last_lookup.checked_at) }}
                    </span>
                  </template>
                  <span v-else class="text-slate-400">—</span>
                </td>
                <td class="px-3 py-2 text-right whitespace-nowrap">
                  <RouterLink
                    :to="`/properties/${p.id}`"
                    class="mr-2 text-xs font-medium text-slate-700 hover:underline"
                  >
                    상세
                  </RouterLink>
                  <button
                    type="button"
                    class="text-xs font-medium text-rose-700 hover:underline"
                    @click="onDelete(p)"
                  >
                    삭제
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <Pager
          v-if="page"
          :page="page.page"
          :total-pages="page.total_pages"
          :total-elements="page.total_elements"
          :disabled="loading"
          @change="goPage"
        />
      </section>

      <section
        aria-labelledby="property-create-heading"
        class="h-fit rounded-xl border border-slate-200 bg-white p-4 shadow-sm"
      >
        <h2 id="property-create-heading" class="mb-3 text-base font-semibold">매물 등록</h2>
        <PropertyForm
          :key="formKey"
          :saving="saving"
          submit-label="등록"
          id-prefix="create"
          @submit="onCreate"
        />
        <StatusBanner
          v-if="formError"
          class="mt-3"
          :code="formError.code"
          :message="formError.message"
          :request-id="formError.requestId"
        />
      </section>
    </div>
  </div>
</template>
