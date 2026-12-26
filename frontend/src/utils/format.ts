/** 값이 없으면 — 로 표시한다(계획서 4.3 함정 6: 0과 결측을 구분, 추정·보간 금지). */
export const EMPTY = '—'

export function isBlank(value: unknown): boolean {
  return value === null || value === undefined || (typeof value === 'string' && value.trim() === '')
}

export function text(value: unknown): string {
  if (isBlank(value)) return EMPTY
  return String(value)
}

export function num(value: number | null | undefined, unit = '', digits = 2): string {
  if (value === null || value === undefined || Number.isNaN(value)) return EMPTY
  const formatted = value.toLocaleString('ko-KR', { maximumFractionDigits: digits })
  return unit ? `${formatted} ${unit}` : formatted
}

const dateTimeFormatter = new Intl.DateTimeFormat('ko-KR', {
  timeZone: 'Asia/Seoul',
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
  hour12: false,
})

/** ISO-8601 시각을 Asia/Seoul 기준 YYYY-MM-DD HH:mm:ss로 표시. */
export function dateTime(value: string | null | undefined): string {
  if (isBlank(value)) return EMPTY
  const date = new Date(value as string)
  if (Number.isNaN(date.getTime())) return String(value)
  const parts = Object.fromEntries(
    dateTimeFormatter.formatToParts(date).map((p) => [p.type, p.value]),
  ) as Record<string, string>
  return `${parts.year}-${parts.month}-${parts.day} ${parts.hour}:${parts.minute}:${parts.second}`
}

export function ms(value: number | null | undefined): string {
  if (value === null || value === undefined) return EMPTY
  return `${value.toLocaleString('ko-KR')} ms`
}

export function prettyJson(value: unknown): string {
  if (value === undefined) return 'null'
  try {
    return JSON.stringify(value, null, 2) ?? 'null'
  } catch {
    return String(value)
  }
}
