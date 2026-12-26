import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import {
  ApiError,
  ClientError,
  buildUrl,
  request,
  requestData,
  requestEnvelope,
  requestNoContent,
  toDisplayError,
} from '@/api/http'
import { envelope, jsonResponse } from './fixtures'

const fetchMock = vi.fn<typeof fetch>()

beforeEach(() => {
  fetchMock.mockReset()
  vi.stubGlobal('fetch', fetchMock)
})
afterEach(() => {
  vi.unstubAllGlobals()
  vi.useRealTimers()
})

describe('buildUrl', () => {
  it('빈 값·null·undefined는 빼고 인코딩한다', () => {
    expect(buildUrl('/api/lookup', { q: '서울 성암로 301', pnu: null, road: '', page: 0 })).toBe(
      '/api/lookup?q=%EC%84%9C%EC%9A%B8+%EC%84%B1%EC%95%94%EB%A1%9C+301&page=0',
    )
    expect(buildUrl('/api/x', { a: undefined })).toBe('/api/x')
  })
})

describe('request', () => {
  it('4xx/5xx여도 봉투 JSON을 돌려준다', async () => {
    fetchMock.mockResolvedValue(
      jsonResponse(envelope('NOT_FOUND', '주소 검색 결과가 없습니다.'), 404, {
        'X-Request-Id': 'deadbeef',
      }),
    )
    const res = await requestEnvelope('/api/lookup', { query: { q: '없는주소' } })
    expect(res.httpStatus).toBe(404)
    expect(res.requestId).toBe('deadbeef')
    expect(res.body.status.code).toBe('NOT_FOUND')
  })

  it('헤더가 없으면 본문 request_id를 쓴다', async () => {
    fetchMock.mockResolvedValue(jsonResponse(envelope('CONFIG_ERROR', 'x', '11112222'), 503))
    const res = await requestEnvelope('/api/lookup')
    expect(res.requestId).toBe('11112222')
  })

  it('X-Admin-Token과 JSON 바디를 붙인다', async () => {
    fetchMock.mockResolvedValue(jsonResponse({ ...envelope('OK', 'ok'), data: { id: 1 } }, 202))
    await requestData('/api/admin/batches', {
      method: 'POST',
      body: { job_type: 'PROPERTY_REVERIFY' },
      adminToken: 'secret-token',
    })
    const [url, init] = fetchMock.mock.calls[0]!
    expect(url).toBe('/api/admin/batches')
    const headers = init?.headers as Record<string, string>
    expect(headers['X-Admin-Token']).toBe('secret-token')
    expect(headers['Content-Type']).toBe('application/json')
    expect(init?.body).toBe('{"job_type":"PROPERTY_REVERIFY"}')
  })

  it('토큰이 없으면 X-Admin-Token 헤더를 보내지 않는다', async () => {
    fetchMock.mockResolvedValue(jsonResponse({ ...envelope('OK', 'ok'), data: null }))
    await requestData('/api/properties')
    const headers = fetchMock.mock.calls[0]![1]?.headers as Record<string, string>
    expect(headers['X-Admin-Token']).toBeUndefined()
  })

  it('네트워크 오류는 ClientError(NETWORK_ERROR)', async () => {
    fetchMock.mockRejectedValue(new TypeError('Failed to fetch'))
    await expect(request('/api/health')).rejects.toMatchObject({ code: 'NETWORK_ERROR' })
  })

  it('JSON이 아닌 오류 응답은 ClientError(INVALID_RESPONSE)', async () => {
    fetchMock.mockResolvedValue(new Response('<html>502 Bad Gateway</html>', { status: 502 }))
    const err = await request('/api/lookup').catch((e: unknown) => e)
    expect(err).toBeInstanceOf(ClientError)
    expect((err as ClientError).code).toBe('INVALID_RESPONSE')
    expect((err as ClientError).httpStatus).toBe(502)
  })

  it('봉투가 아닌 JSON 오류 응답도 INVALID_RESPONSE', async () => {
    fetchMock.mockResolvedValue(jsonResponse({ error: 'Bad Gateway' }, 502))
    await expect(request('/api/lookup')).rejects.toMatchObject({ code: 'INVALID_RESPONSE' })
  })

  it('20초 타임아웃이면 CLIENT_TIMEOUT', async () => {
    vi.useFakeTimers()
    fetchMock.mockImplementation(
      (_url, init) =>
        new Promise((_resolve, reject) => {
          init?.signal?.addEventListener('abort', () =>
            reject(new DOMException('The operation was aborted.', 'AbortError')),
          )
        }),
    )
    const p = request('/api/lookup').catch((e: unknown) => e)
    await vi.advanceTimersByTimeAsync(20_000)
    const err = await p
    expect(err).toBeInstanceOf(ClientError)
    expect((err as ClientError).code).toBe('CLIENT_TIMEOUT')
  })

  it('호출자가 취소하면 ABORTED', async () => {
    fetchMock.mockImplementation(
      (_url, init) =>
        new Promise((_resolve, reject) => {
          init?.signal?.addEventListener('abort', () =>
            reject(new DOMException('aborted', 'AbortError')),
          )
        }),
    )
    const controller = new AbortController()
    const p = request('/api/lookup', { signal: controller.signal }).catch((e: unknown) => e)
    controller.abort()
    expect(await p).toMatchObject({ code: 'ABORTED' })
  })
})

describe('requestData', () => {
  it('OK면 data만 꺼낸다', async () => {
    fetchMock.mockResolvedValue(
      jsonResponse({ ...envelope('OK', 'ok'), data: { items: [], page: 0 } }),
    )
    await expect(requestData('/api/properties')).resolves.toEqual({ items: [], page: 0 })
  })

  it('OK가 아니면 ApiError(status.code, request_id 포함)', async () => {
    fetchMock.mockResolvedValue(
      jsonResponse(envelope('FORBIDDEN', '관리자 토큰이 올바르지 않습니다.', 'cafe0001'), 403),
    )
    const err = await requestData('/api/admin/batches', { method: 'POST' }).catch((e: unknown) => e)
    expect(err).toBeInstanceOf(ApiError)
    expect(err).toMatchObject({ code: 'FORBIDDEN', httpStatus: 403, requestId: 'cafe0001' })
    expect(toDisplayError(err)).toEqual({
      code: 'FORBIDDEN',
      message: '관리자 토큰이 올바르지 않습니다.',
      requestId: 'cafe0001',
    })
  })
})

describe('requestNoContent', () => {
  it('204는 성공', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }))
    await expect(
      requestNoContent('/api/properties/1', { method: 'DELETE' }),
    ).resolves.toBeUndefined()
  })

  it('404 봉투는 ApiError', async () => {
    fetchMock.mockResolvedValue(jsonResponse(envelope('NOT_FOUND', '매물이 없습니다.'), 404))
    await expect(requestNoContent('/api/properties/9', { method: 'DELETE' })).rejects.toMatchObject(
      {
        code: 'NOT_FOUND',
      },
    )
  })
})
