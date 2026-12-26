<script setup lang="ts">
import { computed } from 'vue'
import type { Resolved } from '@/types/ledger'
import { EMPTY, isBlank, text } from '@/utils/format'
import CardShell from './CardShell.vue'
import CopyButton from './CopyButton.vue'

const props = defineProps<{ resolved: Resolved }>()

const rows = computed(() => {
  const r = props.resolved
  const join = (a: string | null, b: string | null, sep: string) =>
    isBlank(a) && isBlank(b) ? EMPTY : `${text(a)}${sep}${text(b)}`
  const platGb = isBlank(r.plat_gb_cd) ? EMPTY : `${text(r.plat_gb_label)} (${r.plat_gb_cd})`
  const apt =
    r.is_apartment_complex === '1'
      ? '공동주택'
      : r.is_apartment_complex === '0'
        ? '비공동주택'
        : EMPTY
  return [
    { label: '도로명주소', value: text(r.road_address) },
    { label: '지번주소', value: text(r.jibun_address) },
    { label: '건물명', value: text(r.building_name) },
    { label: '우편번호', value: text(r.zip_code) },
    { label: '법정동코드', value: text(r.adm_cd), mono: true },
    { label: '시군구·법정동', value: join(r.sigungu_cd, r.bjdong_cd, ' · '), mono: true },
    { label: '대지구분', value: platGb },
    { label: '번·지', value: join(r.bun, r.ji, '-'), mono: true },
    { label: '공동주택 여부', value: apt },
  ]
})
</script>

<template>
  <CardShell title="주소 확정" :subtitle="resolved.source">
    <dl class="divide-y divide-slate-100">
      <div v-for="row in rows" :key="row.label" class="grid grid-cols-[7.5rem_1fr] gap-2 py-1.5">
        <dt class="text-slate-500">{{ row.label }}</dt>
        <dd class="break-words" :class="row.mono ? 'font-mono' : ''">{{ row.value }}</dd>
      </div>
      <div class="grid grid-cols-[7.5rem_1fr] items-center gap-2 py-1.5">
        <dt class="text-slate-500">PNU</dt>
        <dd class="flex flex-wrap items-center gap-2">
          <code class="font-mono font-semibold tracking-wide text-slate-900">{{
            text(resolved.pnu)
          }}</code>
          <CopyButton
            v-if="resolved.pnu"
            :value="resolved.pnu"
            label="PNU 복사"
            aria-label="PNU 복사"
          />
        </dd>
      </div>
    </dl>
  </CardShell>
</template>
