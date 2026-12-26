import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import RawJsonAccordion from '@/components/RawJsonAccordion.vue'

const raw = {
  juso: { results: { common: { totalCount: '1' } } },
  getBrRecapTitleInfo: { response: { header: { resultCode: '00' } } },
  getBrTitleInfo: null,
  getLandUseAttr: { landUses: { field: [{ pnu: '1126010200100830008' }] } },
}

describe('RawJsonAccordion', () => {
  afterEach(() => vi.unstubAllGlobals())

  it('details 5개를 기본 닫힘으로 렌더링한다', () => {
    const w = mount(RawJsonAccordion, { props: { raw, full: { status: { code: 'OK' } } } })
    const details = w.findAll('details')
    expect(details).toHaveLength(5)
    for (const d of details) expect((d.element as HTMLDetailsElement).open).toBe(false)
    expect(details.map((d) => d.get('summary').text())).toEqual([
      expect.stringContaining('주소검색'),
      expect.stringContaining('건축물대장 총괄표제부'),
      expect.stringContaining('건축물대장 표제부'),
      expect.stringContaining('토지이용계획'),
      expect.stringContaining('이 API 응답 전체'),
    ])
  })

  it('pre 안에 pretty JSON을 넣는다', () => {
    const w = mount(RawJsonAccordion, { props: { raw, full: { a: 1 } } })
    const pre = w.get('details[data-key="juso"] pre')
    expect(pre.text()).toBe(JSON.stringify(raw.juso, null, 2))
    expect(pre.classes()).toContain('text-xs')
    expect(pre.classes()).toContain('overflow-x-auto')
  })

  it('원문이 없으면 원문 없음 표시 + 복사 버튼 비활성', () => {
    const w = mount(RawJsonAccordion, { props: { raw } })
    const d = w.get('details[data-key="getBrTitleInfo"]')
    expect(d.text()).toContain('원문 없음')
    expect(d.get('button').attributes('disabled')).toBeDefined()
  })

  it('full이 없거나 showFull=false면 4개만 보인다', () => {
    expect(mount(RawJsonAccordion, { props: { raw } }).findAll('details')).toHaveLength(4)
    expect(
      mount(RawJsonAccordion, { props: { raw, full: {}, showFull: false } }).findAll('details'),
    ).toHaveLength(4)
  })

  it('복사 버튼은 navigator.clipboard.writeText로 JSON을 복사한다', async () => {
    const writeText = vi.fn().mockResolvedValue(undefined)
    vi.stubGlobal('navigator', { ...navigator, clipboard: { writeText } })
    const w = mount(RawJsonAccordion, { props: { raw } })
    await w.get('details[data-key="getLandUseAttr"] button').trigger('click')
    await flushPromises()
    expect(writeText).toHaveBeenCalledWith(JSON.stringify(raw.getLandUseAttr, null, 2))
    expect(w.get('details[data-key="getLandUseAttr"] button').text()).toBe('복사됨')
  })

  it('원문 안의 HTML은 텍스트로만 나온다', () => {
    const w = mount(RawJsonAccordion, {
      props: { raw: { juso: { x: '<script>alert(1)</script>' } } },
    })
    expect(w.find('script').exists()).toBe(false)
    expect(w.get('details[data-key="juso"] pre').text()).toContain('<script>alert(1)</script>')
  })
})
