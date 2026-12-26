import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import StatusBanner from '@/components/StatusBanner.vue'

describe('StatusBanner', () => {
  it('aria-live polite 영역으로 렌더링한다', () => {
    const w = mount(StatusBanner, { props: { code: 'OK', message: '모두 조회했습니다.' } })
    const root = w.get('[data-code="OK"]')
    expect(root.attributes('aria-live')).toBe('polite')
    expect(root.attributes('role')).toBe('status')
    expect(w.text()).toContain('조회 성공')
    expect(w.text()).toContain('OK')
    expect(w.text()).toContain('모두 조회했습니다.')
  })

  it.each([
    ['OK', 'green', '조회 성공'],
    ['PARTIAL', 'yellow', '일부만 조회됨'],
    ['NOT_FOUND', 'red', '주소를 찾지 못했습니다'],
    ['TARGET_MISMATCH', 'red', '요청한 필지와 응답이 달라 결과를 표시하지 않습니다'],
    ['CONFIG_ERROR', 'grey', '데모 설정 필요(관리자)'],
    ['AUTH_ERROR', 'red', '외부 API 인증에 실패했습니다'],
    ['RATE_LIMITED', 'yellow', '호출 한도에 걸렸습니다'],
    ['UPSTREAM_TIMEOUT', 'yellow', '외부 API 응답이 늦습니다'],
    ['UPSTREAM_ERROR', 'red', '외부 API 오류'],
    ['INTERNAL_ERROR', 'red', '서버 내부 오류'],
  ])('%s → %s 배너, 문구 %s', (code, tone, title) => {
    const w = mount(StatusBanner, { props: { code } })
    expect(w.get(`[data-code="${code}"]`).attributes('data-tone')).toBe(tone)
    expect(w.text()).toContain(title)
  })

  it('INTERNAL_ERROR면 request_id를 보여 준다', () => {
    const w = mount(StatusBanner, {
      props: { code: 'INTERNAL_ERROR', message: '처리하지 못한 오류', requestId: '9a8b7c6d' },
    })
    expect(w.get('[data-testid="request-id"]').text()).toBe('9a8b7c6d')
  })

  it('다른 코드에서는 request_id를 기본으로 숨긴다', () => {
    const w = mount(StatusBanner, { props: { code: 'UPSTREAM_ERROR', requestId: '9a8b7c6d' } })
    expect(w.find('[data-testid="request-id"]').exists()).toBe(false)
  })

  it('title로 기본 제목을 바꿀 수 있다', () => {
    const w = mount(StatusBanner, { props: { code: 'NOT_FOUND', title: '매물을 찾지 못했습니다' } })
    expect(w.text()).toContain('매물을 찾지 못했습니다')
    expect(w.text()).not.toContain('주소를 찾지 못했습니다')
  })

  it('메시지는 HTML로 해석하지 않는다', () => {
    const w = mount(StatusBanner, {
      props: { code: 'OK', message: '<img src=x onerror=alert(1)>' },
    })
    expect(w.find('img').exists()).toBe(false)
    expect(w.text()).toContain('<img src=x onerror=alert(1)>')
  })
})
