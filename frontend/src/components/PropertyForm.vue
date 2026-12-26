<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import type { PropertyInput } from '@/types/ledger'

/** 매물 입력 폼. 길이 제한은 api-contract 4장(name ≤200, address ≤300, dong_ho ≤50). */
const props = withDefaults(
  defineProps<{
    initial?: Partial<PropertyInput> | null
    saving?: boolean
    submitLabel?: string
    idPrefix?: string
  }>(),
  { initial: null, saving: false, submitLabel: '저장', idPrefix: 'property' },
)
const emit = defineEmits<{ submit: [input: PropertyInput]; cancel: [] }>()

const form = reactive({
  name: props.initial?.name ?? '',
  address: props.initial?.address ?? '',
  dong_ho: props.initial?.dong_ho ?? '',
  memo: props.initial?.memo ?? '',
})
const touched = ref(false)

const errors = computed(() => {
  const e: Partial<Record<keyof typeof form, string>> = {}
  if (!form.name.trim()) e.name = '매물명을 입력해 주세요.'
  else if (form.name.trim().length > 200) e.name = '매물명은 200자 이하로 입력해 주세요.'
  if (!form.address.trim()) e.address = '주소를 입력해 주세요.'
  else if (form.address.trim().length > 300) e.address = '주소는 300자 이하로 입력해 주세요.'
  if (form.dong_ho.trim().length > 50) e.dong_ho = '동·호는 50자 이하로 입력해 주세요.'
  return e
})

const id = (name: string) => `${props.idPrefix}-${name}`

function submit() {
  touched.value = true
  if (Object.keys(errors.value).length > 0) return
  emit('submit', {
    name: form.name.trim(),
    address: form.address.trim(),
    dong_ho: form.dong_ho.trim() || null,
    memo: form.memo.trim() || null,
  })
}
</script>

<template>
  <form class="space-y-3" novalidate @submit.prevent="submit">
    <div>
      <label :for="id('name')" class="block text-xs font-medium text-slate-600">
        매물명 <span class="text-rose-600">(필수)</span>
      </label>
      <input
        :id="id('name')"
        v-model="form.name"
        type="text"
        maxlength="200"
        required
        :aria-invalid="touched && errors.name ? 'true' : undefined"
        :aria-describedby="touched && errors.name ? id('name-err') : undefined"
        class="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-slate-500 focus:ring-2 focus:ring-slate-300 focus:outline-none"
      />
      <p v-if="touched && errors.name" :id="id('name-err')" class="mt-1 text-xs text-rose-700">
        {{ errors.name }}
      </p>
    </div>
    <div>
      <label :for="id('address')" class="block text-xs font-medium text-slate-600">
        주소 <span class="text-rose-600">(필수)</span>
      </label>
      <input
        :id="id('address')"
        v-model="form.address"
        type="text"
        maxlength="300"
        required
        placeholder="예: 서울특별시 마포구 성암로 301"
        :aria-invalid="touched && errors.address ? 'true' : undefined"
        :aria-describedby="touched && errors.address ? id('address-err') : undefined"
        class="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-slate-500 focus:ring-2 focus:ring-slate-300 focus:outline-none"
      />
      <p
        v-if="touched && errors.address"
        :id="id('address-err')"
        class="mt-1 text-xs text-rose-700"
      >
        {{ errors.address }}
      </p>
    </div>
    <div>
      <label :for="id('dong-ho')" class="block text-xs font-medium text-slate-600"
        >동·호 (선택)</label
      >
      <input
        :id="id('dong-ho')"
        v-model="form.dong_ho"
        type="text"
        maxlength="50"
        placeholder="예: 101동 1203호"
        :aria-invalid="touched && errors.dong_ho ? 'true' : undefined"
        class="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-slate-500 focus:ring-2 focus:ring-slate-300 focus:outline-none"
      />
      <p v-if="touched && errors.dong_ho" class="mt-1 text-xs text-rose-700">
        {{ errors.dong_ho }}
      </p>
    </div>
    <div>
      <label :for="id('memo')" class="block text-xs font-medium text-slate-600">메모 (선택)</label>
      <textarea
        :id="id('memo')"
        v-model="form.memo"
        rows="3"
        class="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-slate-500 focus:ring-2 focus:ring-slate-300 focus:outline-none"
      />
    </div>
    <div class="flex gap-2">
      <button
        type="submit"
        class="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-700 disabled:cursor-wait disabled:opacity-50"
        :disabled="saving"
      >
        {{ saving ? '저장 중...' : submitLabel }}
      </button>
      <slot name="extra-actions" />
    </div>
  </form>
</template>
