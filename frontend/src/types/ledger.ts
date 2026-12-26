/**
 * 백엔드 응답 타입. 기준: 계획서 6장·7.2·7.3 + docs/api-contract.md.
 * JSON 키는 snake_case 그대로 둔다(외부 원문 raw 안의 키는 원문 그대로).
 */

// ---------- 공통 ----------

/** 전체 상태 코드(계획서 6.4(1) 표 + api-contract의 FORBIDDEN). */
export type ServerStatusCode =
  | 'OK'
  | 'PARTIAL'
  | 'NEED_SELECTION'
  | 'NOT_FOUND'
  | 'TARGET_MISMATCH'
  | 'INVALID_INPUT'
  | 'CONFIG_ERROR'
  | 'AUTH_ERROR'
  | 'RATE_LIMITED'
  | 'UPSTREAM_TIMEOUT'
  | 'UPSTREAM_ERROR'
  | 'INTERNAL_ERROR'
  | 'FORBIDDEN'

/**
 * 프런트엔드에서만 쓰는 코드. 서버가 봉투를 돌려주지 못한 경우(연결 실패, 20초 타임아웃,
 * JSON이 아닌 응답)를 배너로 보여 주기 위해 쓴다. 서버 응답에는 나오지 않는다.
 */
export type ClientStatusCode = 'CLIENT_TIMEOUT' | 'NETWORK_ERROR' | 'INVALID_RESPONSE'

export type StatusCode = ServerStatusCode | ClientStatusCode

/** 서비스별 상태(계획서 6.4(2)). */
export type ServiceStatus =
  | 'OK'
  | 'NOT_FOUND'
  | 'MISMATCH'
  | 'AUTH_ERROR'
  | 'RATE_LIMITED'
  | 'TIMEOUT'
  | 'ERROR'
  | 'NOT_CONFIGURED'

export interface StatusInfo {
  code: ServerStatusCode
  message: string | null
}

/** 모든 오류 응답과 성공 응답이 공유하는 봉투(계획서 7.7, api-contract 1장). */
export interface Envelope {
  request_id: string
  checked_at: string
  status: StatusInfo
}

/** 매물·백오피스 성공 응답(api-contract 3장). */
export interface DataEnvelope<T> extends Envelope {
  data: T
}

export interface PageResponse<T> {
  items: T[]
  page: number
  size: number
  total_elements: number
  total_pages: number
}

// ---------- 주소 ----------

export interface Candidate {
  road_address: string | null
  jibun_address: string | null
  building_name: string | null
  zip_code: string | null
  adm_cd: string
  sigungu_cd: string
  bjdong_cd: string
  plat_gb_cd: string
  plat_gb_label: string | null
  bun: string
  ji: string
  pnu: string
  emd_name: string | null
  building_mgmt_no: string | null
  is_apartment_complex: string | null
  raw: Record<string, unknown> | null
}

/** 7.2 resolved. 6.1 확정 정보 중 법정동명·건물관리번호는 백엔드가 넣을 수도 있어 선택 필드로 둔다. */
export interface Resolved {
  road_address: string | null
  jibun_address: string | null
  building_name: string | null
  zip_code: string | null
  adm_cd: string | null
  sigungu_cd: string | null
  bjdong_cd: string | null
  plat_gb_cd: string | null
  plat_gb_label: string | null
  bun: string | null
  ji: string | null
  pnu: string | null
  is_apartment_complex: string | null
  source: string | null
  emd_name?: string | null
  building_mgmt_no?: string | null
}

// ---------- 건축물대장 ----------

/** 6.2 summary + api-contract 2장 추가 필드. 없는 값은 null. */
export interface BuildingSummary {
  bld_nm: string | null
  regstr_gb: string | null
  regstr_kind: string | null
  main_purps: string | null
  etc_purps: string | null
  strct: string | null
  roof: string | null
  plat_area: number | null
  arch_area: number | null
  tot_area: number | null
  vl_rat_estm_tot_area: number | null
  tot_dong_tot_area: number | null
  bc_rat: number | null
  vl_rat: number | null
  grnd_flr_cnt: number | null
  ugrnd_flr_cnt: number | null
  heit: number | null
  hhld_cnt: number | null
  fmly_cnt: number | null
  ho_cnt: number | null
  atch_bld_cnt: number | null
  ride_use_elvt_cnt: number | null
  use_apr_day: string | null
  pms_day: string | null
  stcns_day: string | null
  crtn_day: string | null
  rserthqk_dsgn_apply: string | null
  rserthqk_ablty: string | null
  plat_plc: string | null
  new_plat_plc: string | null
}

export interface BuildingTitle {
  bld_nm: string | null
  dong_nm: string | null
  main_purps: string | null
  plat_plc: string | null
  new_plat_plc: string | null
  plat_area: number | null
  tot_area: number | null
  grnd_flr_cnt: number | null
  ugrnd_flr_cnt: number | null
  use_apr_day: string | null
}

export interface BuildingResult {
  status: ServiceStatus
  source: string | null
  summary_basis: string | null
  summary: BuildingSummary | null
  titles: BuildingTitle[]
  recap: BuildingTitle[]
  message: string | null
  excluded_count: number
  warnings: string[]
  /** 단독 조회(/api/building)에서만 채워진다. /api/lookup은 최상위 raw를 쓴다. */
  raw?: { getBrRecapTitleInfo: unknown; getBrTitleInfo: unknown }
}

// ---------- 토지이용계획 ----------

export interface LandUseItem {
  name: string | null
  code: string | null
  cnflc: string | null
  updated: string | null
}

export interface LandUseResult {
  status: ServiceStatus
  source: string | null
  pnu: string | null
  items: LandUseItem[]
  representative: string[]
  included: string[]
  conflict: string[]
  updated_at: string | null
  message: string | null
  warnings: string[]
  raw?: unknown
}

// ---------- 공식 발급본 슬롯 ----------

export interface OfficialDocumentSlot {
  name: string
  connected: boolean
  planned_provider: string
  status: string
  message: string
}

export interface OfficialDocuments {
  registry: OfficialDocumentSlot
  cadastral_map: OfficialDocumentSlot
}

// ---------- /api/lookup ----------

export interface LookupRaw {
  juso: unknown
  getBrRecapTitleInfo: unknown
  getBrTitleInfo: unknown
  getLandUseAttr: unknown
}

/**
 * 7.2 응답. 오류(4xx/5xx)일 때는 봉투만 올 수 있으므로 봉투 밖 필드는 모두 선택이다.
 */
export interface LookupResponse extends Envelope {
  query?: { q: string | null; pnu: string | null }
  resolved?: Resolved | null
  candidates?: Candidate[]
  building?: BuildingResult | null
  land_use?: LandUseResult | null
  official_documents?: OfficialDocuments | null
  raw?: Partial<LookupRaw> | null
  elapsed_ms?: number
}

export interface LookupQuery {
  q?: string
  pnu?: string
  jibun?: string | null
  road?: string | null
  building_name?: string | null
  propertyId?: number | null
}

// ---------- /api/health (봉투 없음) ----------

export interface HealthResponse {
  status: string
  version: string
  time: string
  db: string
  config: {
    data_go_kr_api_key: boolean
    juso_confm_key: boolean
    vworld_api_key: boolean
    vworld_domain: string | null
  }
}

// ---------- 매물 ----------

export interface LastLookup {
  id: number
  status_code: ServerStatusCode
  checked_at: string
}

export interface Property {
  id: number
  name: string
  address: string
  dong_ho: string | null
  memo: string | null
  pnu: string | null
  road_address: string | null
  jibun_address: string | null
  created_at: string
  updated_at: string
  last_lookup: LastLookup | null
}

export interface PropertyInput {
  name: string
  address: string
  dong_ho: string | null
  memo: string | null
}

export interface PropertyDetail {
  property: Property
  recent_lookups: LookupRow[]
}

// ---------- 백오피스 ----------

export type LookupSource = 'FRONT' | 'ADMIN' | 'BATCH'

export interface LookupRow {
  id: number
  request_id: string
  source: LookupSource
  property_id: number | null
  query_type: string | null
  query_text: string | null
  selected_pnu: string | null
  road_address: string | null
  jibun_address: string | null
  status_code: ServerStatusCode
  status_message: string | null
  building_status: ServiceStatus | null
  land_use_status: ServiceStatus | null
  elapsed_ms: number | null
  checked_at: string
}

export interface LookupDetailCandidate {
  seq: number
  road_address: string | null
  jibun_address: string | null
  building_name: string | null
  zip_code: string | null
  pnu: string | null
  adm_cd: string | null
  plat_gb_cd: string | null
  bun: string | null
  ji: string | null
}

export interface LookupDetailTitle extends BuildingTitle {
  kind: 'RECAP' | 'TITLE'
}

export interface LookupDetailBuilding {
  status: ServiceStatus
  summary_basis: string | null
  message: string | null
  excluded_count: number
  summary: Partial<BuildingSummary> | null
  titles: LookupDetailTitle[]
}

export interface LookupDetailLandUseItem extends LandUseItem {
  seq: number
}

export interface LookupDetailLandUse {
  status: ServiceStatus
  pnu: string | null
  representative: string[]
  updated_at: string | null
  message: string | null
  items: LookupDetailLandUseItem[]
}

export interface ApiCallLog {
  service: string
  operation: string
  http_status: number | null
  result_code: string | null
  item_count: number | null
  elapsed_ms: number | null
  error_code: string | null
  called_at: string
}

export interface LookupDetail extends LookupRow {
  building_name: string | null
  zip_code: string | null
  adm_cd: string | null
  sigungu_cd: string | null
  bjdong_cd: string | null
  plat_gb_cd: string | null
  bun: string | null
  ji: string | null
  is_apartment_complex: string | null
  storage_ok: boolean | null
  candidates: LookupDetailCandidate[]
  building: LookupDetailBuilding | null
  land_use: LookupDetailLandUse | null
  api_calls: ApiCallLog[]
  raw: Partial<LookupRaw> | null
}

export interface LookupFilter {
  status?: string
  source?: string
  from?: string
  to?: string
  q?: string
  page?: number
  size?: number
}

export type ApiServiceName = 'JUSO' | 'BUILDING_HUB' | 'VWORLD'
export type ApiHealthState = 'UP' | 'DOWN' | 'DEGRADED' | 'CONFIG_MISSING' | 'UNKNOWN'

export interface ApiStatus {
  service: ApiServiceName
  status: ApiHealthState
  latency_ms: number | null
  result_code: string | null
  message: string | null
  checked_at: string | null
}

export interface ApiStatusReport {
  latest: ApiStatus[]
  history: ApiStatus[]
  error_counts: Partial<Record<ApiServiceName, number>>
}

export type BatchStatus = 'QUEUED' | 'RUNNING' | 'SUCCESS' | 'PARTIAL' | 'FAILED'

export interface BatchJob {
  id: number
  job_type: string
  status: BatchStatus | string
  trigger_type: string | null
  target_count: number | null
  success_count: number | null
  failure_count: number | null
  message: string | null
  started_at: string | null
  finished_at: string | null
  created_at: string
}

export interface BatchJobItem {
  seq: number
  property_id: number | null
  property_name: string | null
  lookup_history_id: number | null
  status: 'SUCCESS' | 'FAILED' | 'SKIPPED' | string
  message: string | null
  elapsed_ms: number | null
}

export interface BatchJobDetail extends BatchJob {
  items: BatchJobItem[]
}

export interface AdminSummary {
  today_count: number
  status_counts: Partial<Record<ServerStatusCode, number>>
  failures_24h: number
  latest_batch: BatchJob | null
  api_status: ApiStatus[]
  recent: LookupRow[]
  recent_failures: LookupRow[]
}
