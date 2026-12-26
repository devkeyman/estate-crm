import type { Candidate, LookupResponse } from '@/types/ledger'

/** 계획서 7.2 예시 기준. PNU는 19자리 규칙(4.2)에 맞춘 값이다. */
export function okLookup(): LookupResponse {
  return {
    request_id: '1f2e3d4c',
    checked_at: '2026-12-23T10:00:00+09:00',
    status: { code: 'OK', message: '건축물대장과 토지이용계획을 모두 조회했습니다.' },
    query: { q: '서울특별시 마포구 성암로 301', pnu: null },
    resolved: {
      road_address: '서울특별시 마포구 성암로 301 (상암동)',
      jibun_address: '서울특별시 마포구 상암동 1595',
      building_name: '한국지역정보개발원(KLID Tower)',
      zip_code: '03923',
      adm_cd: '1144012700',
      sigungu_cd: '11440',
      bjdong_cd: '12700',
      plat_gb_cd: '0',
      plat_gb_label: '대지',
      bun: '1595',
      ji: '0000',
      pnu: '1144012700115950000',
      is_apartment_complex: '0',
      source: '행정안전부 도로명주소 검색 API',
    },
    candidates: [],
    building: {
      status: 'OK',
      source: '국토교통부_건축HUB_건축물대장정보 서비스 (15134735)',
      summary_basis: '표제부',
      summary: null,
      titles: [],
      recap: [],
      message: null,
      excluded_count: 0,
      warnings: [],
    },
    land_use: {
      status: 'OK',
      source: 'VWorld',
      pnu: '1144012700115950000',
      items: [],
      representative: [],
      included: [],
      conflict: [],
      updated_at: null,
      message: null,
      warnings: [],
    },
    official_documents: null,
    raw: { juso: { results: {} }, getBrRecapTitleInfo: {}, getBrTitleInfo: {}, getLandUseAttr: {} },
    elapsed_ms: 842,
  }
}

export function candidate(overrides: Partial<Candidate> = {}): Candidate {
  return {
    road_address: '서울특별시 강남구 테헤란로 152 (역삼동)',
    jibun_address: '서울특별시 강남구 역삼동 737',
    building_name: '강남파이낸스센터',
    zip_code: '06236',
    adm_cd: '1168010100',
    sigungu_cd: '11680',
    bjdong_cd: '10100',
    plat_gb_cd: '0',
    plat_gb_label: '대지',
    bun: '0737',
    ji: '0000',
    pnu: '1168010100107370000',
    emd_name: '역삼동',
    building_mgmt_no: null,
    is_apartment_complex: '0',
    raw: {},
    ...overrides,
  }
}

export function envelope(code: string, message: string, requestId = 'abcd1234') {
  return {
    request_id: requestId,
    checked_at: '2026-12-27T10:00:00+09:00',
    status: { code, message },
  }
}

/** fetch 모의 응답 생성. */
export function jsonResponse(
  body: unknown,
  status = 200,
  headers: Record<string, string> = {},
): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json', ...headers },
  })
}
