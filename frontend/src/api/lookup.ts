import type { HealthResponse, LookupQuery, LookupResponse } from '@/types/ledger'
import { request, requestEnvelope, type HttpResponse } from './http'

/**
 * GET /api/lookup. 4xx/5xx여도 봉투를 그대로 돌려준다(화면이 status.code로 분기).
 * 후보 선택 시에는 pnu·jibun·road·building_name을 넘긴다(계획서 7.2 주석).
 * propertyId가 있으면 백엔드가 이력과 매물에 연결한다(계획서 6.6).
 */
export function fetchLookup(
  query: LookupQuery,
  signal?: AbortSignal,
): Promise<HttpResponse<LookupResponse> & { body: LookupResponse }> {
  return requestEnvelope<LookupResponse>('/api/lookup', {
    query: {
      q: query.q,
      pnu: query.pnu,
      jibun: query.jibun,
      road: query.road,
      building_name: query.building_name,
      propertyId: query.propertyId,
    },
    signal,
  })
}

/** GET /api/health (봉투 없음, 계획서 7.3). */
export async function fetchHealth(): Promise<HealthResponse | null> {
  const res = await request<HealthResponse>('/api/health')
  return res.body
}
