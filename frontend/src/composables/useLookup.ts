import { computed, ref, shallowRef } from 'vue'
import { fetchLookup } from '@/api/lookup'
import { ClientError } from '@/api/http'
import type { Candidate, LookupQuery, LookupResponse, StatusCode } from '@/types/ledger'

/**
 * 화면 분기(계획서 8.3 흐름 13).
 * - candidates: NEED_SELECTION → 후보 목록
 * - result: OK / PARTIAL → 카드 표시
 * - mismatch: TARGET_MISMATCH → 결과 차단, 원본 JSON만
 * - status: 그 밖의 코드 → 배너만(원본 JSON은 볼 수 있다)
 * - client-error: 서버 봉투를 받지 못함(연결 실패·타임아웃)
 */
export type LookupView = 'idle' | 'candidates' | 'result' | 'mismatch' | 'status' | 'client-error'

export interface LookupClientError {
  code: StatusCode
  message: string
}

export interface UseLookupOptions {
  /** 매물 상세에서 시작한 조회면 매물 id를 돌려준다(계획서 6.6). */
  propertyId?: () => number | null | undefined
}

export function useLookup(options: UseLookupOptions = {}) {
  const loading = ref(false)
  const error = ref<LookupClientError | null>(null)
  const result = shallowRef<LookupResponse | null>(null)
  const httpStatus = ref<number | null>(null)
  /** 마지막 NEED_SELECTION 후보. 후보를 고른 뒤에도 다시 고를 수 있게 남겨 둔다. */
  const candidates = shallowRef<Candidate[]>([])
  const selected = shallowRef<Candidate | null>(null)

  let controller: AbortController | null = null
  let seq = 0

  const code = computed<StatusCode | null>(() => {
    if (error.value) return error.value.code
    return result.value?.status.code ?? null
  })

  const view = computed<LookupView>(() => {
    if (error.value) return 'client-error'
    const c = result.value?.status.code
    if (!c) return 'idle'
    if (c === 'NEED_SELECTION') return 'candidates'
    if (c === 'OK' || c === 'PARTIAL') return 'result'
    if (c === 'TARGET_MISMATCH') return 'mismatch'
    return 'status'
  })

  async function run(query: LookupQuery): Promise<LookupResponse | null> {
    controller?.abort()
    const current = new AbortController()
    controller = current
    const mySeq = ++seq

    loading.value = true
    error.value = null

    try {
      const res = await fetchLookup(
        { ...query, propertyId: options.propertyId?.() ?? null },
        current.signal,
      )
      if (mySeq !== seq) return null
      result.value = res.body
      httpStatus.value = res.httpStatus
      if (res.body.status.code === 'NEED_SELECTION') {
        candidates.value = res.body.candidates ?? []
        selected.value = null
      }
      return res.body
    } catch (e) {
      if (mySeq !== seq) return null
      if (e instanceof ClientError && e.code === 'ABORTED') return null
      result.value = null
      httpStatus.value = e instanceof ClientError ? e.httpStatus : null
      error.value =
        e instanceof ClientError && e.code !== 'ABORTED'
          ? { code: e.code, message: e.message }
          : { code: 'INVALID_RESPONSE', message: e instanceof Error ? e.message : String(e) }
      return null
    } finally {
      if (mySeq === seq) {
        loading.value = false
        controller = null
      }
    }
  }

  /** 주소 문자열로 조회. 새 검색이므로 이전 후보는 지운다. 빈 문자열 판정은 서버(INVALID_INPUT)가 한다. */
  function lookup(q: string): Promise<LookupResponse | null> {
    candidates.value = []
    selected.value = null
    return run({ q: q.trim() })
  }

  /** PNU 단독 조회(계획서 7.2: /api/lookup?pnu=...). */
  function lookupByPnu(pnu: string): Promise<LookupResponse | null> {
    candidates.value = []
    selected.value = null
    return run({ pnu: pnu.trim() })
  }

  /** 후보 선택 → 그 후보의 PNU와 주소 문자열을 넘겨 조회(계획서 7.2 주석). */
  function selectCandidate(candidate: Candidate): Promise<LookupResponse | null> {
    selected.value = candidate
    return run({
      pnu: candidate.pnu,
      jibun: candidate.jibun_address,
      road: candidate.road_address,
      building_name: candidate.building_name,
    })
  }

  function reset(): void {
    controller?.abort()
    controller = null
    seq++
    loading.value = false
    error.value = null
    result.value = null
    httpStatus.value = null
    candidates.value = []
    selected.value = null
  }

  return {
    loading,
    error,
    result,
    httpStatus,
    code,
    view,
    candidates,
    selected,
    lookup,
    lookupByPnu,
    selectCandidate,
    reset,
  }
}

export type UseLookupReturn = ReturnType<typeof useLookup>
