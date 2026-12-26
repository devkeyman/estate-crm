package dev.moonjong.crmledger.lookup.dto;

import dev.moonjong.crmledger.common.StatusInfo;
import dev.moonjong.crmledger.landuse.dto.LandUseResult;
import java.time.OffsetDateTime;

/** /api/land-use 응답(api-contract.md 2장). land_use에는 raw가 포함된다. */
public record LandUseLookupResponse(
        String requestId,
        OffsetDateTime checkedAt,
        StatusInfo status,
        Query query,
        LandUseResult landUse) {

    public record Query(String pnu) {
    }
}
