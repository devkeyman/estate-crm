import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { useLookup } from '@/composables/useLookup'
import { candidate, envelope, jsonResponse, okLookup } from './fixtures'

const fetchMock = vi.fn<typeof fetch>()

beforeEach(() => {
  fetchMock.mockReset()
  vi.stubGlobal('fetch', fetchMock)
})
afterEach(() => vi.unstubAllGlobals())

function calledUrl(index = 0): URL {
  return new URL(String(fetchMock.mock.calls[index]![0]), 'http://localhost')
}

describe('useLookup', () => {
  it('OK → result 화면, loading 토글', async () => {
    fetchMock.mockResolvedValue(jsonResponse(okLookup()))
    const s = useLookup()
    const p = s.lookup('  서울특별시 마포구 성암로 301  ')
    expect(s.loading.value).toBe(true)
    await p
    expect(s.loading.value).toBe(false)
    expect(s.view.value).toBe('result')
    expect(s.code.value).toBe('OK')
    expect(calledUrl().pathname).toBe('/api/lookup')
    expect(calledUrl().searchParams.get('q')).toBe('서울특별시 마포구 성암로 301')
    expect(calledUrl().searchParams.has('propertyId')).toBe(false)
  })

  it('PARTIAL도 result 화면', async () => {
    fetchMock.mockResolvedValue(
      jsonResponse({ ...okLookup(), status: { code: 'PARTIAL', message: '건축물대장 없음' } }),
    )
    const s = useLookup()
    await s.lookup('서울특별시 중랑구 상봉동 83-8')
    expect(s.view.value).toBe('result')
  })

  it('NEED_SELECTION → 후보 목록, 후보 선택 시 pnu·jibun·road·building_name 전달', async () => {
    const c1 = candidate()
    const c2 = candidate({
      pnu: '1168010100107380000',
      jibun_address: '서울특별시 강남구 역삼동 738',
    })
    fetchMock.mockResolvedValueOnce(
      jsonResponse({
        ...envelope('NEED_SELECTION', '후보가 2건입니다.'),
        candidates: [c1, c2],
        raw: { juso: {} },
      }),
    )
    const s = useLookup()
    await s.lookup('테헤란로')
    expect(s.view.value).toBe('candidates')
    expect(s.candidates.value).toHaveLength(2)

    fetchMock.mockResolvedValueOnce(jsonResponse(okLookup()))
    await s.selectCandidate(c2)
    const url = calledUrl(1)
    expect(url.searchParams.get('pnu')).toBe(c2.pnu)
    expect(url.searchParams.get('jibun')).toBe(c2.jibun_address)
    expect(url.searchParams.get('road')).toBe(c2.road_address)
    expect(url.searchParams.get('building_name')).toBe(c2.building_name)
    expect(url.searchParams.has('q')).toBe(false)
    expect(s.view.value).toBe('result')
    // 후보는 다시 고를 수 있게 남는다
    expect(s.candidates.value).toHaveLength(2)
    expect(s.selected.value?.pnu).toBe(c2.pnu)
  })

  it('매물에서 시작하면 propertyId를 후보 선택까지 유지한다', async () => {
    fetchMock.mockResolvedValueOnce(
      jsonResponse({ ...envelope('NEED_SELECTION', '후보'), candidates: [candidate()] }),
    )
    const s = useLookup({ propertyId: () => 7 })
    await s.lookup('테헤란로')
    expect(calledUrl(0).searchParams.get('propertyId')).toBe('7')
    fetchMock.mockResolvedValueOnce(jsonResponse(okLookup()))
    await s.selectCandidate(candidate())
    expect(calledUrl(1).searchParams.get('propertyId')).toBe('7')
  })

  it('lookupByPnu는 pnu만 보낸다', async () => {
    fetchMock.mockResolvedValue(jsonResponse(okLookup()))
    const s = useLookup()
    await s.lookupByPnu('1126010200100830008')
    expect(calledUrl().searchParams.get('pnu')).toBe('1126010200100830008')
    expect(calledUrl().searchParams.has('q')).toBe(false)
  })

  it('TARGET_MISMATCH(409) → mismatch 화면(결과 차단)', async () => {
    fetchMock.mockResolvedValue(
      jsonResponse(
        { ...okLookup(), status: { code: 'TARGET_MISMATCH', message: '대상 불일치' } },
        409,
      ),
    )
    const s = useLookup()
    await s.lookup('x')
    expect(s.view.value).toBe('mismatch')
    expect(s.httpStatus.value).toBe(409)
  })

  it.each([
    ['NOT_FOUND', 404],
    ['INVALID_INPUT', 400],
    ['CONFIG_ERROR', 503],
    ['AUTH_ERROR', 502],
    ['RATE_LIMITED', 429],
    ['UPSTREAM_TIMEOUT', 504],
    ['UPSTREAM_ERROR', 502],
    ['INTERNAL_ERROR', 500],
  ])('%s(%i) 봉투도 읽어 status 화면으로 분기', async (code, http) => {
    fetchMock.mockResolvedValue(jsonResponse(envelope(code, `${code} 메시지`), http))
    const s = useLookup()
    await s.lookup('서울')
    expect(s.error.value).toBeNull()
    expect(s.view.value).toBe('status')
    expect(s.code.value).toBe(code)
    expect(s.result.value?.status.message).toBe(`${code} 메시지`)
  })

  it('연결 실패 → client-error', async () => {
    fetchMock.mockRejectedValue(new TypeError('Failed to fetch'))
    const s = useLookup()
    await s.lookup('서울')
    expect(s.view.value).toBe('client-error')
    expect(s.error.value?.code).toBe('NETWORK_ERROR')
    expect(s.loading.value).toBe(false)
  })

  it('새 조회가 시작되면 이전 응답은 무시한다', async () => {
    let resolveFirst: (r: Response) => void = () => undefined
    fetchMock
      .mockImplementationOnce(
        (_u, init) =>
          new Promise<Response>((resolve, reject) => {
            resolveFirst = resolve
            init?.signal?.addEventListener('abort', () =>
              reject(new DOMException('aborted', 'AbortError')),
            )
          }),
      )
      .mockResolvedValueOnce(jsonResponse(envelope('NOT_FOUND', '두 번째')))
    const s = useLookup()
    const first = s.lookup('첫 번째')
    await s.lookup('두 번째')
    resolveFirst(jsonResponse(okLookup()))
    await first
    expect(s.result.value?.status.message).toBe('두 번째')
    expect(s.loading.value).toBe(false)
  })
})
