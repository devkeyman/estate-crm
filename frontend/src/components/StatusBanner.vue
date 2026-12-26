<script setup lang="ts">
import { computed, ref } from 'vue'
import { statusMeta, toneClasses } from '@/utils/status'

const props = withDefaults(
  defineProps<{
    /** status.code(서버) 또는 프런트엔드 전용 코드. */
    code: string
    message?: string | null
    requestId?: string | null
    /** 화면 맥락에 맞게 기본 제목을 바꿀 때(예: 매물 NOT_FOUND). */
    title?: string | null
    /** INTERNAL_ERROR가 아니어도 request_id를 보여 줄 때. */
    showRequestId?: boolean
  }>(),
  { message: null, requestId: null, title: null, showRequestId: false },
)

const meta = computed(() => statusMeta(props.code))
const tone = computed(() => toneClasses[meta.value.tone])
const heading = computed(() => props.title ?? meta.value.title)
const displayRequestId = computed(
  () => (props.code === 'INTERNAL_ERROR' || props.showRequestId) && !!props.requestId,
)

const root = ref<HTMLElement | null>(null)
/** 조회 결과가 나오면 화면이 배너로 포커스를 옮길 수 있게 노출(계획서 8.1 키보드 포커스 이동). */
defineExpose({ focus: () => root.value?.focus() })
</script>

<template>
  <div
    ref="root"
    tabindex="-1"
    aria-live="polite"
    aria-atomic="true"
    role="status"
    :data-tone="meta.tone"
    :data-code="code"
    class="flex gap-3 rounded-lg border px-4 py-3 focus:outline-none focus-visible:ring-2 focus-visible:ring-slate-400"
    :class="tone.box"
  >
    <span class="mt-1.5 h-2.5 w-2.5 shrink-0 rounded-full" :class="tone.dot" aria-hidden="true" />
    <div class="min-w-0 flex-1">
      <p class="flex flex-wrap items-baseline gap-x-2 font-semibold">
        <span>{{ heading }}</span>
        <code class="rounded bg-white/60 px-1.5 py-0.5 font-mono text-xs font-medium">{{
          code
        }}</code>
      </p>
      <p v-if="message" class="mt-1 text-sm break-words">{{ message }}</p>
      <p v-if="meta.hint" class="mt-1 text-sm opacity-80">{{ meta.hint }}</p>
      <p v-if="displayRequestId" class="mt-1 text-sm">
        request_id:
        <code class="font-mono font-semibold" data-testid="request-id">{{ requestId }}</code>
      </p>
      <slot />
    </div>
  </div>
</template>
