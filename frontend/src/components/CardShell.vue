<script setup lang="ts">
withDefaults(
  defineProps<{ title: string; subtitle?: string | null; tag?: 'section' | 'article' }>(),
  {
    subtitle: null,
    tag: 'section',
  },
)
</script>

<template>
  <component
    :is="tag"
    class="flex min-w-0 flex-col rounded-xl border border-slate-200 bg-white shadow-sm"
  >
    <header
      class="flex flex-wrap items-start justify-between gap-2 border-b border-slate-100 px-4 py-3"
    >
      <div class="min-w-0">
        <h2 class="text-base font-semibold text-slate-900">{{ title }}</h2>
        <p v-if="subtitle" class="mt-0.5 text-xs text-slate-500">{{ subtitle }}</p>
      </div>
      <div class="flex items-center gap-2">
        <slot name="actions" />
      </div>
    </header>
    <div class="min-w-0 flex-1 px-4 py-3 text-sm text-slate-800">
      <slot />
    </div>
  </component>
</template>
