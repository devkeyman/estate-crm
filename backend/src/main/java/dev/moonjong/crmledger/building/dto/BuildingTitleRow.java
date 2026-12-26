package dev.moonjong.crmledger.building.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;

/** titles[]/recap[] 원소(api-contract.md 2장). raw(item 원문)는 building_title.raw 저장용이며 응답에는 나가지 않는다. */
public record BuildingTitleRow(
        String bldNm,
        String dongNm,
        String mainPurps,
        String platPlc,
        String newPlatPlc,
        BigDecimal platArea,
        BigDecimal totArea,
        Integer grndFlrCnt,
        Integer ugrndFlrCnt,
        String useAprDay,
        @JsonIgnore JsonNode raw) {
}
