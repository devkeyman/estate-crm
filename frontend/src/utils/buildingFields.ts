import type { BuildingSummary } from '@/types/ledger'
import { num, text } from './format'

/** 요약 표 항목(계획서 4.3 표의 표시 라벨). 위반건축물 여부는 이 API에 없으므로 넣지 않는다. */
export interface SummaryField {
  key: keyof BuildingSummary
  label: string
  format: (value: unknown) => string
}

const t = (v: unknown) => text(v)
const area = (v: unknown) => num(v as number | null, '㎡')
const ratio = (v: unknown) => num(v as number | null, '%')
const count = (v: unknown) => num(v as number | null, '', 0)
const meter = (v: unknown) => num(v as number | null, 'm')

export const SUMMARY_FIELDS: SummaryField[] = [
  { key: 'bld_nm', label: '건물명', format: t },
  { key: 'plat_plc', label: '대지위치', format: t },
  { key: 'new_plat_plc', label: '도로명대지위치', format: t },
  { key: 'regstr_gb', label: '대장구분', format: t },
  { key: 'regstr_kind', label: '대장종류', format: t },
  { key: 'main_purps', label: '주용도', format: t },
  { key: 'etc_purps', label: '기타용도', format: t },
  { key: 'strct', label: '구조', format: t },
  { key: 'roof', label: '지붕', format: t },
  { key: 'plat_area', label: '대지면적', format: area },
  { key: 'arch_area', label: '건축면적', format: area },
  { key: 'tot_area', label: '연면적', format: area },
  { key: 'vl_rat_estm_tot_area', label: '용적률산정연면적', format: area },
  { key: 'tot_dong_tot_area', label: '총동연면적', format: area },
  { key: 'bc_rat', label: '건폐율', format: ratio },
  { key: 'vl_rat', label: '용적률', format: ratio },
  { key: 'grnd_flr_cnt', label: '지상층수', format: count },
  { key: 'ugrnd_flr_cnt', label: '지하층수', format: count },
  { key: 'heit', label: '높이', format: meter },
  { key: 'hhld_cnt', label: '세대수', format: count },
  { key: 'fmly_cnt', label: '가구수', format: count },
  { key: 'ho_cnt', label: '호수', format: count },
  { key: 'atch_bld_cnt', label: '부속건축물수', format: count },
  { key: 'ride_use_elvt_cnt', label: '승용승강기수', format: count },
  { key: 'use_apr_day', label: '사용승인일', format: t },
  { key: 'pms_day', label: '허가일', format: t },
  { key: 'stcns_day', label: '착공일', format: t },
  { key: 'crtn_day', label: '생성일자', format: t },
  { key: 'rserthqk_dsgn_apply', label: '내진설계적용여부', format: t },
  { key: 'rserthqk_ablty', label: '내진능력', format: t },
]
