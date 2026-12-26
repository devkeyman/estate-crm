<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<template>
  <div class="py-16 text-center">
    <h1 class="text-xl font-bold">페이지를 찾을 수 없습니다</h1>
    <p class="mt-2 text-sm text-slate-600">주소를 확인하거나 아래 링크로 이동해 주세요.</p>
    <RouterLink to="/" class="mt-4 inline-block text-sm font-medium underline"
      >공적장부 조회로 이동</RouterLink
    >
  </div>
</template>
