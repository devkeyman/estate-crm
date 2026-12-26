// @vitest-environment node
import { readdirSync, readFileSync, statSync } from 'node:fs'
import { join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { describe, expect, it } from 'vitest'

function files(dir: string): string[] {
  return readdirSync(dir).flatMap((name) => {
    const p = join(dir, name)
    return statSync(p).isDirectory() ? files(p) : [p]
  })
}

const SRC = fileURLToPath(new URL('../src', import.meta.url))

describe('정적 규칙(계획서 8.1, 문서 형식 규칙)', () => {
  const sources = files(SRC).filter((f) => /\.(vue|ts)$/.test(f))

  it('v-html을 쓰지 않는다', () => {
    const offenders = sources.filter((f) => /\bv-html\b/.test(readFileSync(f, 'utf8')))
    expect(offenders).toEqual([])
  })

  it('관리자 토큰을 브라우저 저장소에 두지 않는다', () => {
    const offenders = sources.filter((f) =>
      /localStorage|sessionStorage|document\.cookie/.test(readFileSync(f, 'utf8')),
    )
    expect(offenders).toEqual([])
  })

  it('겹낫표를 쓰지 않는다', () => {
    const offenders = sources.filter((f) => /[「」『』]/.test(readFileSync(f, 'utf8')))
    expect(offenders).toEqual([])
  })
})
