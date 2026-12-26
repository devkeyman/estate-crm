package dev.moonjong.crmledger.landuse.dto;

/** 토지이용계획 항목: 명칭·코드·포함/저촉·기준일(계획서 6.3). */
public record LandUseItemRow(String name, String code, String cnflc, String updated) {
}
