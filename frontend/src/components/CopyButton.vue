<script setup lang="ts">
import { onBeforeUnmount, ref } from 'vue'
import { copyText } from '@/utils/clipboard'

const props = withDefaults(defineProps<{ value: string; label?: string; disabled?: boolean }>(), {
  label: '복사',
  disabled: false,
})

const state = ref<'idle' | 'done' | 'failed'>('idle')
let timer: ReturnType<typeof setTimeout> | undefined

async function onClick() {
  const ok = await copyText(props.value)
  state.value = ok ? 'done' : 'failed'
  clearTimeout(timer)
  timer = setTimeout(() => (state.value = 'idle'), 1500)
}

onBeforeUnmount(() => clearTimeout(timer))
</script>

<template>
  <button
    type="button"
    class="inline-flex items-center rounded-md border border-slate-300 bg-white px-2 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50 focus:outline-none focus-visible:ring-2 focus-visible:ring-slate-400 disabled:cursor-not-allowed disabled:opacity-50"
    :disabled="disabled"
    @click="onClick"
  >
    <span v-if="state === 'done'">복사됨</span>
    <span v-else-if="state === 'failed'">복사 실패</span>
    <span v-else>{{ label }}</span>
  </button>
</template>
