package dev.moonjong.crmledger.building.dto;

import java.math.BigDecimal;

/**
 * 건축물대장 요약(계획서 6.2 + api-contract.md 2장). 없는 값은 null.
 * 이 API에는 위반건축물 여부 필드가 없으므로 넣지 않는다(계획서 4.3 #7).
 */
public record BuildingSummary(
        String bldNm,
        String regstrGb,
        String regstrKind,
        String mainPurps,
        String etcPurps,
        String strct,
        String roof,
        BigDecimal platArea,
        BigDecimal archArea,
        BigDecimal totArea,
        BigDecimal bcRat,
        BigDecimal vlRat,
        BigDecimal vlRatEstmTotArea,
        BigDecimal totDongTotArea,
        Integer grndFlrCnt,
        Integer ugrndFlrCnt,
        Integer hhldCnt,
        Integer fmlyCnt,
        Integer hoCnt,
        Integer atchBldCnt,
        Integer rideUseElvtCnt,
        BigDecimal heit,
        String useAprDay,
        String pmsDay,
        String stcnsDay,
        String crtnDay,
        String rserthqkDsgnApply,
        String rserthqkAblty,
        String platPlc,
        String newPlatPlc) {
}
