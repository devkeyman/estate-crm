<script setup lang="ts">
import { ref } from 'vue'

withDefaults(
  defineProps<{
    loading?: boolean
    examples?: string[]
    /** INVALID_INPUT일 때 입력창 아래에 보여 줄 안내(계획서 6.4: 입력창 안내). */
    invalidMessage?: string | null
  }>(),
  { loading: false, examples: () => [], invalidMessage: null },
)

const model = defineModel<string>({ default: '' })
const emit = defineEmits<{ submit: [q: string] }>()
const input = ref<HTMLInputElement | null>(null)

function submit() {
  emit('submit', model.value)
}

function useExample(example: string) {
  model.value = example
  emit('submit', example)
}

defineExpose({ focus: () => input.value?.focus() })
</script>

<template>
  <form role="search" class="space-y-3" @submit.prevent="submit">
    <label for="lookup-q" class="block text-sm font-medium text-slate-700">주소 검색</label>
    <div class="flex flex-col gap-2 sm:flex-row">
      <input
        id="lookup-q"
        ref="input"
        v-model="model"
        type="search"
        name="q"
        autocomplete="off"
        maxlength="200"
        placeholder="도로명주소 또는 지번주소 예: 서울특별시 마포구 성암로 301"
        class="min-w-0 flex-1 rounded-lg border px-3 py-2.5 text-base shadow-sm focus:border-slate-500 focus:ring-2 focus:ring-slate-300 focus:outline-none"
        :class="invalidMessage ? 'border-amber-400' : 'border-slate-300'"
        :aria-invalid="invalidMessage ? 'true' : undefined"
        :aria-describedby="invalidMessage ? 'lookup-q-hint' : undefined"
      />
      <button
        type="submit"
        class="inline-flex items-center justify-center rounded-lg bg-slate-900 px-5 py-2.5 font-medium text-white shadow-sm hover:bg-slate-700 focus:outline-none focus-visible:ring-2 focus-visible:ring-slate-500 focus-visible:ring-offset-2 disabled:cursor-wait disabled:bg-slate-500"
        :disabled="loading"
      >
        {{ loading ? '조회 중...' : '조회' }}
      </button>
    </div>
    <p v-if="invalidMessage" id="lookup-q-hint" class="text-sm text-amber-800">
      {{ invalidMessage }}
    </p>
    <div v-if="examples.length" class="flex flex-wrap items-center gap-2">
      <span class="text-xs text-slate-500">예시 주소</span>
      <button
        v-for="ex in examples"
        :key="ex"
        type="button"
        class="rounded-full border border-slate-300 bg-white px-3 py-1 text-xs text-slate-700 hover:border-slate-500 hover:bg-slate-50 focus:outline-none focus-visible:ring-2 focus-visible:ring-slate-400 disabled:opacity-50"
        :disabled="loading"
        @click="useExample(ex)"
      >
        {{ ex }}
      </button>
    </div>
  </form>
</template>
