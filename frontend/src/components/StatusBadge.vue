<script setup lang="ts">
import { computed } from 'vue'
import { badgeTone, toneClasses } from '@/utils/status'
import { EMPTY } from '@/utils/format'

const props = defineProps<{ value: string | null | undefined; label?: string | null }>()
const cls = computed(() => toneClasses[badgeTone(props.value)].badge)
</script>

<template>
  <span
    class="inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium whitespace-nowrap ring-1 ring-inset"
    :class="cls"
  >
    {{ label ?? value ?? EMPTY }}
  </span>
</template>
