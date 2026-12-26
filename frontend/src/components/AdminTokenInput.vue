<script setup lang="ts">
import { adminToken, clearAdminToken } from '@/stores/adminToken'

withDefaults(defineProps<{ id?: string }>(), { id: 'admin-token' })
</script>

<template>
  <div class="space-y-1">
    <label :for="id" class="block text-xs font-medium text-slate-600">관리자 토큰</label>
    <div class="flex gap-2">
      <input
        :id="id"
        v-model="adminToken"
        type="password"
        autocomplete="off"
        spellcheck="false"
        placeholder="X-Admin-Token"
        :aria-describedby="`${id}-help`"
        class="w-56 min-w-0 rounded-md border border-slate-300 px-2.5 py-1.5 font-mono text-sm focus:border-slate-500 focus:ring-2 focus:ring-slate-300 focus:outline-none"
      />
      <button
        v-if="adminToken"
        type="button"
        class="rounded-md border border-slate-300 px-2 py-1 text-xs text-slate-600 hover:bg-slate-50"
        @click="clearAdminToken"
      >
        지우기
      </button>
    </div>
    <p :id="`${id}-help`" class="text-xs text-slate-500">
      브라우저 메모리에만 보관하며 새로고침하면 사라집니다.
    </p>
  </div>
</template>
