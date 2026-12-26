import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import BuildingCard from '@/components/BuildingCard.vue'
import LandUseCard from '@/components/LandUseCard.vue'
import OfficialDocsCards from '@/components/OfficialDocsCards.vue'
import ParcelCard from '@/components/ParcelCard.vue'
import type { BuildingResult, BuildingSummary, LandUseResult } from '@/types/ledger'
import { okLookup } from './fixtures'

function building(overrides: Partial<BuildingResult> = {}): BuildingResult {
  return { ...okLookup().building!, ...overrides }
}

function landUse(overrides: Partial<LandUseResult> = {}): LandUseResult {
  return { ...okLookup().land_use!, ...overrides }
}

describe('BuildingCard', () => {
  it('NOT_FOUND 문구', () => {
    const w = mount(BuildingCard, { props: { building: building({ status: 'NOT_FOUND' }) } })
    expect(w.get('[data-testid="building-message"]').text()).toBe('등록된 건축물대장이 없습니다.')
    expect(w.find('table').exists()).toBe(false)
  })

  it('MISMATCH면 요약을 숨긴다', () => {
    const w = mount(BuildingCard, {
      props: {
        building: building({ status: 'MISMATCH', summary: { bld_nm: 'X' } as BuildingSummary }),
      },
    })
    expect(w.text()).toContain('요청한 필지와 응답이 달라 결과를 표시하지 않습니다')
    expect(w.find('table').exists()).toBe(false)
  })

  it('없는 값은 — 로, 0은 0으로, excluded_count 경고', () => {
    const summary = {
      bld_nm: '테스트빌딩',
      ugrnd_flr_cnt: 0,
      heit: null,
    } as unknown as BuildingSummary
    const w = mount(BuildingCard, {
      props: {
        building: building({
          summary,
          excluded_count: 2,
          summary_basis: '총괄표제부',
          titles: [
            {
              bld_nm: null,
              dong_nm: '101동',
              main_purps: '공동주택',
              plat_plc: null,
              new_plat_plc: null,
              plat_area: null,
              tot_area: 12345.6,
              grnd_flr_cnt: 25,
              ugrnd_flr_cnt: 3,
              use_apr_day: '2015-06-30',
            },
          ],
        }),
      },
    })
    expect(w.get('[data-testid="building-excluded"]').text()).toBe(
      '일부 응답이 요청 필지와 달라 제외했습니다 2건',
    )
    const rows = Object.fromEntries(
      w
        .findAll('tbody tr')
        .map((tr) => [tr.find('th').exists() ? tr.get('th').text() : '', tr.get('td').text()]),
    )
    expect(rows['건물명']).toBe('테스트빌딩')
    expect(rows['지하층수']).toBe('0')
    expect(rows['높이']).toBe('—')
    expect(w.text()).toContain('101동')
    expect(w.text()).not.toContain('위반건축물')
  })
})

describe('LandUseCard', () => {
  it('대표 배지와 포함/저촉 그룹', () => {
    const w = mount(LandUseCard, {
      props: {
        landUse: landUse({
          representative: ['일반상업지역'],
          items: [
            { name: '도시지역', code: 'UQA01X', cnflc: '포함', updated: '2022-07-14' },
            { name: '일반상업지역', code: 'UQA220', cnflc: '포함', updated: '2022-07-14' },
            { name: '건축선', code: 'ZA0013', cnflc: '저촉', updated: '2019-11-21' },
          ],
        }),
      },
    })
    expect(w.get('[data-testid="representative"]').text()).toBe('일반상업지역')
    const headings = w.findAll('h3').map((h) => h.text())
    expect(headings[0]).toContain('포함')
    expect(headings[0]).toContain('2건')
    expect(headings[1]).toContain('저촉')
  })

  it('NOT_FOUND 문구', () => {
    const w = mount(LandUseCard, { props: { landUse: landUse({ status: 'NOT_FOUND' }) } })
    expect(w.get('[data-testid="land-use-message"]').text()).toBe('토지이용계획 정보가 없습니다.')
  })
})

describe('OfficialDocsCards', () => {
  it('회색·점선 슬롯 2개와 배지, 발급번호 같은 값은 없다', () => {
    const w = mount(OfficialDocsCards)
    const reg = w.get('[data-testid="official-registry"]')
    const cad = w.get('[data-testid="official-cadastral_map"]')
    expect(reg.classes()).toContain('border-dashed')
    expect(reg.text()).toContain('연동 예정 슬롯 (CODEF)')
    expect(cad.text()).toContain('연동 예정 슬롯 (대행·정부24)')
    expect(reg.text()).toContain('NOT_INTEGRATED')
  })
})

describe('ParcelCard', () => {
  it('PNU와 복사 버튼', () => {
    const w = mount(ParcelCard, { props: { resolved: okLookup().resolved! } })
    expect(w.text()).toContain('1144012700115950000')
    expect(w.text()).toContain('1595-0000')
    expect(w.get('button').text()).toBe('PNU 복사')
  })
})
