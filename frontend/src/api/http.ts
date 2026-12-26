/**
 * fetch 래퍼(계획서 3.3·8.1).
 * - 4xx/5xx여도 본문 JSON 봉투를 읽어 status.code로 분기할 수 있게 돌려준다.
 * - AbortController 20초 타임아웃.
 * - 관리자 쓰기 API용 X-Admin-Token 헤더 첨부 옵션.
 */
import type { ClientStatusCode, DataEnvelope, Envelope, ServerStatusCode } from '@/types/ledger'

export const DEFAULT_TIMEOUT_MS = 20_000

export type QueryValue = string | number | boolean | null | undefined
export type QueryParams = Record<string, QueryValue>

export interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  query?: QueryParams
  body?: unknown
  adminToken?: string | null
  timeoutMs?: number
  /** 호출자가 이전 요청을 취소할 때 쓰는 신호(예: 새 조회 시작). */
  signal?: AbortSignal
}

export interface HttpResponse<B> {
  httpStatus: number
  /** 응답 헤더 X-Request-Id(없으면 본문 request_id). */
  requestId: string | null
  /** 204 등 본문이 없으면 null. */
  body: B | null
}

/** 서버가 봉투를 돌려주지 못한 경우(연결 실패, 타임아웃, JSON이 아닌 응답, 호출자 취소). */
export class ClientError extends Error {
  readonly code: ClientStatusCode | 'ABORTED'
  readonly httpStatus: number | null

  constructor(
    code: ClientStatusCode | 'ABORTED',
    message: string,
    httpStatus: number | null = null,
  ) {
    super(message)
    this.name = 'ClientError'
    this.code = code
    this.httpStatus = httpStatus
  }
}

/** 서버가 봉투를 돌려줬지만 status.code가 기대(OK)와 다른 경우. */
export class ApiError extends Error {
  readonly code: ServerStatusCode
  readonly httpStatus: number
  readonly requestId: string | null
  readonly envelope: Envelope

  constructor(envelope: Envelope, httpStatus: number, requestId: string | null) {
    super(envelope.status.message ?? envelope.status.code)
    this.name = 'ApiError'
    this.code = envelope.status.code
    this.httpStatus = httpStatus
    this.requestId = requestId ?? envelope.request_id ?? null
    this.envelope = envelope
  }
}

export function buildUrl(path: string, query?: QueryParams): string {
  if (!query) return path
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries(query)) {
    if (value === undefined || value === null) continue
    const text = String(value)
    if (text === '') continue
    params.append(key, text)
  }
  const qs = params.toString()
  return qs ? `${path}?${qs}` : path
}

export function isEnvelope(value: unknown): value is Envelope {
  if (typeof value !== 'object' || value === null) return false
  const status = (value as { status?: unknown }).status
  return (
    typeof status === 'object' &&
    status !== null &&
    typeof (status as { code?: unknown }).code === 'string'
  )
}

/**
 * 기본 요청. 서버가 응답만 하면(상태 코드 무관) 본문을 돌려준다.
 * 네트워크 오류·타임아웃·JSON이 아닌 응답만 ClientError로 던진다.
 */
export async function request<B>(
  path: string,
  options: RequestOptions = {},
): Promise<HttpResponse<B>> {
  const {
    method = 'GET',
    query,
    body,
    adminToken,
    timeoutMs = DEFAULT_TIMEOUT_MS,
    signal,
  } = options

  const controller = new AbortController()
  let timedOut = false
  const timer = setTimeout(() => {
    timedOut = true
    controller.abort()
  }, timeoutMs)
  const onExternalAbort = () => controller.abort()
  if (signal) {
    if (signal.aborted) controller.abort()
    else signal.addEventListener('abort', onExternalAbort, { once: true })
  }

  const headers: Record<string, string> = { Accept: 'application/json' }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (adminToken) headers['X-Admin-Token'] = adminToken

  let response: Response
  try {
    response = await fetch(buildUrl(path, query), {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
      signal: controller.signal,
    })
  } catch (error) {
    if (timedOut) {
      throw new ClientError(
        'CLIENT_TIMEOUT',
        `서버 응답이 ${Math.round(timeoutMs / 1000)}초 안에 오지 않았습니다. 잠시 후 다시 시도해 주세요.`,
      )
    }
    if (controller.signal.aborted) {
      throw new ClientError('ABORTED', '요청이 취소되었습니다.')
    }
    const detail = error instanceof Error ? ` (${error.message})` : ''
    throw new ClientError('NETWORK_ERROR', `서버에 연결하지 못했습니다${detail}.`)
  } finally {
    clearTimeout(timer)
    signal?.removeEventListener('abort', onExternalAbort)
  }

  const headerRequestId = response.headers.get('X-Request-Id')

  let text: string
  try {
    text = await response.text()
  } catch {
    throw new ClientError('INVALID_RESPONSE', '응답 본문을 읽지 못했습니다.', response.status)
  }

  if (text.trim() === '') {
    if (response.ok) return { httpStatus: response.status, requestId: headerRequestId, body: null }
    throw new ClientError(
      'INVALID_RESPONSE',
      `서버가 빈 오류 응답을 돌려주었습니다 (HTTP ${response.status}).`,
      response.status,
    )
  }

  let parsed: unknown
  try {
    parsed = JSON.parse(text)
  } catch {
    throw new ClientError(
      'INVALID_RESPONSE',
      `서버 응답이 JSON 형식이 아닙니다 (HTTP ${response.status}).`,
      response.status,
    )
  }

  if (!response.ok && !isEnvelope(parsed)) {
    throw new ClientError(
      'INVALID_RESPONSE',
      `서버가 정해진 오류 형식이 아닌 응답을 돌려주었습니다 (HTTP ${response.status}).`,
      response.status,
    )
  }

  const bodyRequestId = isEnvelope(parsed) ? parsed.request_id : null
  return {
    httpStatus: response.status,
    requestId: headerRequestId ?? bodyRequestId ?? null,
    body: parsed as B,
  }
}

/** 봉투를 꼭 받아야 하는 요청. status.code와 무관하게 봉투를 돌려준다(조회 화면용). */
export async function requestEnvelope<E extends Envelope>(
  path: string,
  options: RequestOptions = {},
): Promise<HttpResponse<E> & { body: E }> {
  const res = await request<E>(path, options)
  if (!isEnvelope(res.body)) {
    throw new ClientError('INVALID_RESPONSE', '서버 응답에 상태 정보가 없습니다.', res.httpStatus)
  }
  return { ...res, body: res.body }
}

/** status.code가 OK일 때 data만 꺼낸다. 그 밖의 코드는 ApiError로 던진다(매물·백오피스용). */
export async function requestData<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const res = await requestEnvelope<DataEnvelope<T>>(path, options)
  if (res.body.status.code !== 'OK') {
    throw new ApiError(res.body, res.httpStatus, res.requestId)
  }
  return res.body.data
}

/** 204처럼 본문 없는 성공을 기대하는 요청. 봉투가 오면 OK가 아닐 때 ApiError. */
export async function requestNoContent(path: string, options: RequestOptions = {}): Promise<void> {
  const res = await request<unknown>(path, options)
  if (res.body === null) return
  if (isEnvelope(res.body) && res.body.status.code !== 'OK') {
    throw new ApiError(res.body, res.httpStatus, res.requestId)
  }
}

export interface DisplayError {
  code: string
  message: string
  requestId: string | null
}

/** 화면 배너에 넣을 수 있는 형태로 오류를 바꾼다. */
export function toDisplayError(error: unknown): DisplayError {
  if (error instanceof ApiError) {
    return { code: error.code, message: error.message, requestId: error.requestId }
  }
  if (error instanceof ClientError) {
    return { code: error.code, message: error.message, requestId: null }
  }
  return {
    code: 'INVALID_RESPONSE',
    message: error instanceof Error ? error.message : '알 수 없는 오류가 발생했습니다.',
    requestId: null,
  }
}
