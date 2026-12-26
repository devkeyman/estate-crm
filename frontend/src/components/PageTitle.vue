<script setup lang="ts">
withDefaults(defineProps<{ title: string; description?: string | null; area?: string | null }>(), {
  description: null,
  area: null,
})
</script>

<template>
  <div class="mb-6 flex flex-wrap items-end justify-between gap-3">
    <div>
      <p v-if="area" class="text-xs font-medium tracking-wide text-slate-500">{{ area }}</p>
      <h1 class="text-xl font-bold text-slate-900 sm:text-2xl">{{ title }}</h1>
      <p v-if="description" class="mt-1 text-sm text-slate-600">{{ description }}</p>
    </div>
    <div class="flex flex-wrap items-center gap-2">
      <slot />
    </div>
  </div>
</template>
