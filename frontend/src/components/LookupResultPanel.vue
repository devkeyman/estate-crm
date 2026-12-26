<script setup lang="ts">
import { nextTick, ref, watch } from 'vue'
import type { UseLookupReturn } from '@/composables/useLookup'
import BuildingCard from './BuildingCard.vue'
import CandidateList from './CandidateList.vue'
import LandUseCard from './LandUseCard.vue'
import OfficialDocsCards from './OfficialDocsCards.vue'
import ParcelCard from './ParcelCard.vue'
import RawJsonAccordion from './RawJsonAccordion.vue'
import StatusBanner from './StatusBanner.vue'

/** 조회 결과 영역. 조회 화면과 매물 상세가 같이 쓴다(계획서 8.4: 카드 컴포넌트 재사용). */
const props = defineProps<{ state: UseLookupReturn }>()

const banner = ref<InstanceType<typeof StatusBanner> | null>(null)

// 결과가 바뀌면 배너로 포커스를 옮긴다(키보드 사용자가 결과 위치를 바로 알 수 있게).
watch(
  () => [props.state.result.value, props.state.error.value] as const,
  async ([r, e]) => {
    if (!r && !e) return
    await nextTick()
    banner.value?.focus()
  },
)

const s = props.state
</script>

<template>
  <div class="space-y-5">
    <StatusBanner
      v-if="s.error.value"
      ref="banner"
      :code="s.error.value.code"
      :message="s.error.value.message"
    />
    <StatusBanner
      v-else-if="s.result.value"
      ref="banner"
      :code="s.result.value.status.code"
      :message="s.result.value.status.message"
      :request-id="s.result.value.request_id"
    >
      <p v-if="s.result.value.elapsed_ms !== undefined" class="mt-1 text-xs opacity-70">
        응답 {{ s.result.value.elapsed_ms.toLocaleString('ko-KR') }} ms · request_id
        {{ s.result.value.request_id }}
      </p>
    </StatusBanner>

    <CandidateList
      v-if="s.view.value === 'candidates'"
      :candidates="s.candidates.value"
      :disabled="s.loading.value"
      @select="s.selectCandidate"
    />
    <details
      v-else-if="s.candidates.value.length > 1"
      class="rounded-lg border border-slate-200 bg-white px-4 py-2 text-sm"
    >
      <summary class="cursor-pointer text-slate-700">
        다른 후보 다시 고르기 ({{ s.candidates.value.length }}건)
      </summary>
      <div class="mt-3">
        <CandidateList
          :candidates="s.candidates.value"
          :disabled="s.loading.value"
          :selected-pnu="s.selected.value?.pnu ?? null"
          @select="s.selectCandidate"
        />
      </div>
    </details>

    <template v-if="s.view.value === 'result' && s.result.value">
      <slot name="before-cards" :result="s.result.value" />
      <div class="grid gap-4 md:grid-cols-2">
        <ParcelCard v-if="s.result.value.resolved" :resolved="s.result.value.resolved" />
        <BuildingCard
          v-if="s.result.value.building"
          :building="s.result.value.building"
          class="md:row-span-2"
        />
        <LandUseCard v-if="s.result.value.land_use" :land-use="s.result.value.land_use" />
      </div>
      <OfficialDocsCards :documents="s.result.value.official_documents" />
    </template>

    <template v-if="s.view.value === 'mismatch' && s.result.value">
      <p class="rounded-lg border border-rose-200 bg-white px-4 py-3 text-sm text-slate-700">
        대상 대조에 실패해 요약 표를 표시하지 않습니다. 아래 원본 JSON에서 응답 내용을 확인할 수
        있습니다.
      </p>
      <OfficialDocsCards :documents="s.result.value.official_documents" />
    </template>

    <RawJsonAccordion v-if="s.result.value" :raw="s.result.value.raw" :full="s.result.value" />
  </div>
</template>
