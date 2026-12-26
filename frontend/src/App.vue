<script setup lang="ts">
import { ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'

interface NavItem {
  to: string
  label: string
  exact?: boolean
}

const FRONT_NAV: NavItem[] = [
  { to: '/', label: '공적장부 조회', exact: true },
  { to: '/properties', label: '매물' },
]
const ADMIN_NAV: NavItem[] = [
  { to: '/admin', label: '대시보드', exact: true },
  { to: '/admin/lookups', label: '수집 이력' },
  { to: '/admin/api-status', label: 'API 상태' },
  { to: '/admin/batches', label: '배치' },
]

/** 계획서 8.1 푸터 고지 문구(그대로). */
const DISCLAIMER =
  '공공데이터포털·VWorld 무료 조회 API 응답이며 법적 효력이 있는 공식 발급본이 아닙니다. 등기부등본·지적도 등본은 CODEF/대행 연동 예정입니다.'

const route = useRoute()
const menuOpen = ref(false)
watch(
  () => route.fullPath,
  () => (menuOpen.value = false),
)

function isActive(item: NavItem): boolean {
  if (item.exact) return route.path === item.to
  return route.path === item.to || route.path.startsWith(`${item.to}/`)
}

const linkClass = (item: NavItem) =>
  isActive(item)
    ? 'bg-slate-900 text-white'
    : 'text-slate-700 hover:bg-slate-100 hover:text-slate-900'
</script>

<template>
  <div class="flex min-h-screen flex-col">
    <a
      href="#main"
      class="sr-only focus:not-sr-only focus:fixed focus:top-2 focus:left-2 focus:z-50 focus:rounded focus:bg-white focus:px-3 focus:py-2 focus:shadow"
    >
      본문으로 건너뛰기
    </a>

    <header class="border-b border-slate-200 bg-white">
      <div class="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-4 py-3">
        <RouterLink to="/" class="min-w-0">
          <p class="text-lg font-bold tracking-tight text-slate-900">공적장부 조회 PoC</p>
          <p class="text-xs text-slate-500">
            위시켓 160247 · 부동산 계약 CRM 공적장부 연동 프로토타입 · 새로고침
          </p>
        </RouterLink>
        <button
          type="button"
          class="rounded-md border border-slate-300 px-3 py-1.5 text-sm md:hidden"
          :aria-expanded="menuOpen"
          aria-controls="main-nav"
          @click="menuOpen = !menuOpen"
        >
          {{ menuOpen ? '메뉴 닫기' : '메뉴' }}
        </button>
        <nav
          id="main-nav"
          aria-label="주 메뉴"
          class="w-full md:flex md:w-auto md:items-center md:gap-6"
          :class="menuOpen ? 'block' : 'hidden'"
        >
          <div class="py-2 md:py-0">
            <p class="mb-1 text-[11px] font-semibold tracking-wide text-slate-400 md:hidden">
              프론트오피스
            </p>
            <ul class="flex flex-col gap-1 md:flex-row">
              <li v-for="item in FRONT_NAV" :key="item.to">
                <RouterLink
                  :to="item.to"
                  class="block rounded-md px-3 py-1.5 text-sm font-medium"
                  :class="linkClass(item)"
                  :aria-current="isActive(item) ? 'page' : undefined"
                >
                  {{ item.label }}
                </RouterLink>
              </li>
            </ul>
          </div>
          <div class="border-t border-slate-100 py-2 md:border-t-0 md:border-l md:py-0 md:pl-6">
            <p
              class="mb-1 text-[11px] font-semibold tracking-wide text-slate-400 md:mr-2 md:mb-0 md:inline"
            >
              백오피스
            </p>
            <ul class="flex flex-col gap-1 md:inline-flex md:flex-row">
              <li v-for="item in ADMIN_NAV" :key="item.to">
                <RouterLink
                  :to="item.to"
                  class="block rounded-md px-3 py-1.5 text-sm font-medium"
                  :class="linkClass(item)"
                  :aria-current="isActive(item) ? 'page' : undefined"
                >
                  {{ item.label }}
                </RouterLink>
              </li>
            </ul>
          </div>
        </nav>
      </div>
    </header>

    <main id="main" class="mx-auto w-full max-w-6xl flex-1 px-4 py-6 sm:py-8">
      <RouterView />
    </main>

    <footer class="border-t border-slate-200 bg-white">
      <div class="mx-auto max-w-6xl space-y-1 px-4 py-4 text-xs text-slate-500">
        <p data-testid="disclaimer">{{ DISCLAIMER }}</p>
        <p>
          매물 화면은 데모용 데이터이며 클라이언트 CRM 본체가 아닙니다. 백오피스는 데모 단계라
          로그인이 없습니다.
        </p>
      </div>
    </footer>
  </div>
</template>
