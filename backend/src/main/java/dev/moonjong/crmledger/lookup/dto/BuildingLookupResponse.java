package dev.moonjong.crmledger.lookup.dto;

import dev.moonjong.crmledger.building.dto.BuildingResult;
import dev.moonjong.crmledger.common.StatusInfo;
import java.time.OffsetDateTime;

/** /api/building 응답(api-contract.md 2장). building에는 raw가 포함된다. */
public record BuildingLookupResponse(
        String requestId,
        OffsetDateTime checkedAt,
        StatusInfo status,
        Query query,
        BuildingResult building) {

    public record Query(String pnu, String sigunguCd, String bjdongCd, String platGbCd, String bun, String ji) {
    }
}
