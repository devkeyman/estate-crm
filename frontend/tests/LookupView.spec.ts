import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import App from '@/App.vue'
import { routes } from '@/router'
import { candidate, envelope, jsonResponse, okLookup } from './fixtures'

const fetchMock = vi.fn<typeof fetch>()

beforeEach(() => {
  fetchMock.mockReset()
  vi.stubGlobal('fetch', fetchMock)
})
afterEach(() => vi.unstubAllGlobals())

async function mountApp(path = '/') {
  const router = createRouter({ history: createMemoryHistory(), routes })
  await router.push(path)
  await router.isReady()
  const w = mount(App, { global: { plugins: [router] }, attachTo: document.body })
  await flushPromises()
  return w
}

describe('공적장부 조회 화면', () => {
  it('셸: 제목·부제·푸터 고지', async () => {
    const w = await mountApp()
    expect(w.text()).toContain('공적장부 조회 PoC')
    expect(w.text()).toContain(
      '위시켓 160247 · 부동산 계약 CRM 공적장부 연동 프로토타입 · 새로고침',
    )
    expect(w.get('[data-testid="disclaimer"]').text()).toBe(
      '공공데이터포털·VWorld 무료 조회 API 응답이며 법적 효력이 있는 공식 발급본이 아닙니다. 등기부등본·지적도 등본은 CODEF/대행 연동 예정입니다.',
    )
    w.unmount()
  })

  it('예시 칩 → NEED_SELECTION 후보 → 선택 → 카드와 원본 JSON', async () => {
    fetchMock
      .mockResolvedValueOnce(
        jsonResponse({
          ...envelope('NEED_SELECTION', '후보가 2건입니다.'),
          candidates: [candidate(), candidate({ pnu: '1168010100107380000' })],
          raw: { juso: {} },
        }),
      )
      .mockResolvedValueOnce(jsonResponse(okLookup()))
    const w = await mountApp()
    const chips = w.findAll('button').filter((b) => b.text() === '서울특별시 마포구 성암로 301')
    expect(chips).toHaveLength(1)
    await chips[0]!.trigger('click')
    await flushPromises()
    expect((w.get('#lookup-q').element as HTMLInputElement).value).toBe(
      '서울특별시 마포구 성암로 301',
    )
    expect(w.text()).toContain('주소 후보 2건')

    await w.get('section[aria-labelledby="candidate-heading"] li button').trigger('click')
    await flushPromises()
    expect(w.text()).toContain('조회 성공')
    expect(w.text()).toContain('1144012700115950000')
    expect(w.text()).toContain('건축물대장')
    expect(w.text()).toContain('연동 예정 슬롯 (CODEF)')
    expect(w.findAll('details[data-key]')).toHaveLength(5)
    w.unmount()
  })

  it('TARGET_MISMATCH면 카드 없이 원본 JSON만', async () => {
    fetchMock.mockResolvedValue(
      jsonResponse({ ...okLookup(), status: { code: 'TARGET_MISMATCH', message: '불일치' } }, 409),
    )
    const w = await mountApp()
    await w.get('#lookup-q').setValue('서울특별시 중랑구 상봉동 83-8')
    await w.get('form[role="search"]').trigger('submit')
    await flushPromises()
    expect(w.text()).toContain('요청한 필지와 응답이 달라 결과를 표시하지 않습니다')
    expect(w.text()).not.toContain('주소 확정')
    expect(w.findAll('details[data-key]').length).toBeGreaterThan(0)
    w.unmount()
  })

  it('INVALID_INPUT이면 입력창 안내', async () => {
    fetchMock.mockResolvedValue(
      jsonResponse(envelope('INVALID_INPUT', '시·도·시군구·도로명까지 입력해 주세요'), 400),
    )
    const w = await mountApp()
    await w.get('form[role="search"]').trigger('submit')
    await flushPromises()
    expect(w.get('#lookup-q').attributes('aria-invalid')).toBe('true')
    expect(w.get('#lookup-q-hint').text()).toBe('시·도·시군구·도로명까지 입력해 주세요')
    w.unmount()
  })
})
