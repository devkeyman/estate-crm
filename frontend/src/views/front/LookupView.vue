<script setup lang="ts">
import { computed, ref } from 'vue'
import { useLookup } from '@/composables/useLookup'
import LookupResultPanel from '@/components/LookupResultPanel.vue'
import PageTitle from '@/components/PageTitle.vue'
import SearchBar from '@/components/SearchBar.vue'

/** 예시 주소 칩 3개(계획서 8.3-2). */
const EXAMPLES = [
  '서울특별시 마포구 성암로 301',
  '서울특별시 종로구 청운동 1번지',
  '서울특별시 중랑구 상봉동 83-8',
]

const q = ref('')
const state = useLookup()

const invalidMessage = computed(() =>
  state.result.value?.status.code === 'INVALID_INPUT'
    ? (state.result.value.status.message ?? '검색어를 확인해 주세요.')
    : null,
)

function onSubmit(value: string) {
  void state.lookup(value)
}
</script>

<template>
  <div>
    <PageTitle
      area="프론트오피스"
      title="공적장부 조회"
      description="주소 하나로 PNU 변환, 건축물대장 요약, 토지이용계획을 실제 공공데이터 응답으로 확인합니다."
    />
    <div class="mb-6 rounded-xl border border-slate-200 bg-white p-4 shadow-sm sm:p-5">
      <SearchBar
        v-model="q"
        :loading="state.loading.value"
        :examples="EXAMPLES"
        :invalid-message="invalidMessage"
        @submit="onSubmit"
      />
    </div>
    <LookupResultPanel :state="state" />
  </div>
</template>
