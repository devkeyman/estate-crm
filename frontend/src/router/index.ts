import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import LookupView from '@/views/front/LookupView.vue'

/** 라우트(계획서 8.2). history mode이므로 Nginx try_files fallback이 필요하다(9.3). */
export const routes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'lookup',
    component: LookupView,
    meta: { title: '공적장부 조회', area: 'front' },
  },
  {
    path: '/properties',
    name: 'properties',
    component: () => import('@/views/front/PropertiesView.vue'),
    meta: { title: '매물', area: 'front' },
  },
  {
    path: '/properties/:id',
    name: 'property-detail',
    component: () => import('@/views/front/PropertyDetailView.vue'),
    props: true,
    meta: { title: '매물 상세', area: 'front' },
  },
  {
    path: '/admin',
    name: 'admin-dashboard',
    component: () => import('@/views/admin/AdminDashboardView.vue'),
    meta: { title: '대시보드', area: 'admin' },
  },
  {
    path: '/admin/lookups',
    name: 'admin-lookups',
    component: () => import('@/views/admin/AdminLookupsView.vue'),
    meta: { title: '수집 이력', area: 'admin' },
  },
  {
    path: '/admin/lookups/:id',
    name: 'admin-lookup-detail',
    component: () => import('@/views/admin/AdminLookupDetailView.vue'),
    props: true,
    meta: { title: '수집 이력 상세', area: 'admin' },
  },
  {
    path: '/admin/api-status',
    name: 'admin-api-status',
    component: () => import('@/views/admin/AdminApiStatusView.vue'),
    meta: { title: 'API 상태', area: 'admin' },
  },
  {
    path: '/admin/batches',
    name: 'admin-batches',
    component: () => import('@/views/admin/AdminBatchesView.vue'),
    meta: { title: '배치', area: 'admin' },
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('@/views/NotFoundView.vue'),
    meta: { title: '페이지 없음' },
  },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior: (_to, _from, saved) => saved ?? { top: 0 },
})

router.afterEach((to) => {
  const title = typeof to.meta.title === 'string' ? to.meta.title : null
  document.title = title ? `${title} · 공적장부 조회 PoC` : '공적장부 조회 PoC'
})

export default router
