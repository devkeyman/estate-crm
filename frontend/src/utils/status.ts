/**
 * 상태 코드별 배너 색·문구(계획서 6.4(1) 표의 화면 열).
 */
export type Tone = 'green' | 'yellow' | 'red' | 'grey' | 'blue'

export interface StatusMeta {
  tone: Tone
  title: string
  /** 사용자가 할 수 있는 조치(있을 때만). */
  hint?: string
}

const META: Record<string, StatusMeta> = {
  OK: { tone: 'green', title: '조회 성공' },
  PARTIAL: { tone: 'yellow', title: '일부만 조회됨' },
  NEED_SELECTION: {
    tone: 'blue',
    title: '후보 선택 필요',
    hint: '아래 후보 중 하나를 고르면 그 필지로 조회를 이어 갑니다.',
  },
  NOT_FOUND: { tone: 'red', title: '주소를 찾지 못했습니다' },
  TARGET_MISMATCH: { tone: 'red', title: '요청한 필지와 응답이 달라 결과를 표시하지 않습니다' },
  INVALID_INPUT: {
    tone: 'yellow',
    title: '입력을 확인해 주세요',
    hint: '시·도·시군구·도로명까지 입력해 주세요.',
  },
  CONFIG_ERROR: { tone: 'grey', title: '데모 설정 필요(관리자)' },
  AUTH_ERROR: {
    tone: 'red',
    title: '외부 API 인증에 실패했습니다',
    hint: '관리자는 .env의 API 키와 VWorld 등록 도메인을 확인해 주세요.',
  },
  RATE_LIMITED: {
    tone: 'yellow',
    title: '호출 한도에 걸렸습니다',
    hint: '잠시 후 다시 시도해 주세요.',
  },
  UPSTREAM_TIMEOUT: {
    tone: 'yellow',
    title: '외부 API 응답이 늦습니다',
    hint: '잠시 후 다시 시도해 주세요.',
  },
  UPSTREAM_ERROR: { tone: 'red', title: '외부 API 오류' },
  INTERNAL_ERROR: {
    tone: 'red',
    title: '서버 내부 오류',
    hint: '문의 시 아래 request_id를 알려 주세요.',
  },
  FORBIDDEN: {
    tone: 'red',
    title: '관리자 토큰이 필요합니다',
    hint: '올바른 관리자 토큰을 입력해 주세요.',
  },
  // 프런트엔드 전용 코드(서버 봉투를 받지 못한 경우)
  CLIENT_TIMEOUT: { tone: 'yellow', title: '응답 시간 초과' },
  NETWORK_ERROR: { tone: 'red', title: '서버에 연결하지 못했습니다' },
  INVALID_RESPONSE: { tone: 'red', title: '응답 형식 오류' },
}

const FALLBACK: StatusMeta = { tone: 'grey', title: '알 수 없는 상태' }

export function statusMeta(code: string): StatusMeta {
  return META[code] ?? FALLBACK
}

/** 배너·배지 공용 색 클래스(Tailwind). */
export const toneClasses: Record<Tone, { box: string; badge: string; dot: string }> = {
  green: {
    box: 'border-emerald-300 bg-emerald-50 text-emerald-900',
    badge: 'bg-emerald-100 text-emerald-800 ring-emerald-300',
    dot: 'bg-emerald-500',
  },
  yellow: {
    box: 'border-amber-300 bg-amber-50 text-amber-900',
    badge: 'bg-amber-100 text-amber-900 ring-amber-300',
    dot: 'bg-amber-500',
  },
  red: {
    box: 'border-rose-300 bg-rose-50 text-rose-900',
    badge: 'bg-rose-100 text-rose-800 ring-rose-300',
    dot: 'bg-rose-500',
  },
  grey: {
    box: 'border-slate-300 bg-slate-100 text-slate-800',
    badge: 'bg-slate-100 text-slate-700 ring-slate-300',
    dot: 'bg-slate-400',
  },
  blue: {
    box: 'border-sky-300 bg-sky-50 text-sky-900',
    badge: 'bg-sky-100 text-sky-800 ring-sky-300',
    dot: 'bg-sky-500',
  },
}

/** 서비스별 상태·API 상태·배치 상태를 배지 색으로. */
export function badgeTone(value: string | null | undefined): Tone {
  switch (value) {
    case 'OK':
    case 'UP':
    case 'SUCCESS':
      return 'green'
    case 'PARTIAL':
    case 'NOT_FOUND':
    case 'RATE_LIMITED':
    case 'TIMEOUT':
    case 'UPSTREAM_TIMEOUT':
    case 'DEGRADED':
    case 'INVALID_INPUT':
    case 'SKIPPED':
      return 'yellow'
    case 'NEED_SELECTION':
    case 'QUEUED':
    case 'RUNNING':
      return 'blue'
    case 'NOT_CONFIGURED':
    case 'CONFIG_ERROR':
    case 'CONFIG_MISSING':
    case 'UNKNOWN':
    case null:
    case undefined:
      return 'grey'
    default:
      return 'red'
  }
}

export const SERVICE_STATUS_LABEL: Record<string, string> = {
  OK: '정상',
  NOT_FOUND: '자료 없음',
  MISMATCH: '대상 불일치',
  AUTH_ERROR: '인증 실패',
  RATE_LIMITED: '호출 제한',
  TIMEOUT: '시간 초과',
  ERROR: '오류',
  NOT_CONFIGURED: '키 미설정',
}

export const API_SERVICE_LABEL: Record<string, string> = {
  JUSO: '도로명주소 검색',
  BUILDING_HUB: '건축HUB 건축물대장',
  VWORLD: 'VWorld 토지이용계획',
}

export const OVERALL_CODES = [
  'OK',
  'PARTIAL',
  'NEED_SELECTION',
  'NOT_FOUND',
  'TARGET_MISMATCH',
  'INVALID_INPUT',
  'CONFIG_ERROR',
  'AUTH_ERROR',
  'RATE_LIMITED',
  'UPSTREAM_TIMEOUT',
  'UPSTREAM_ERROR',
  'INTERNAL_ERROR',
] as const
