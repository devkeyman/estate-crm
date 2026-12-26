import { ref } from 'vue'

/**
 * 관리자 토큰(계획서 7.9). 모듈 수준 ref로 브라우저 메모리에만 둔다.
 * 웹 스토리지나 쿠키에 저장하지 않으므로 새로고침하면 사라진다.
 */
export const adminToken = ref('')

export function clearAdminToken(): void {
  adminToken.value = ''
}
