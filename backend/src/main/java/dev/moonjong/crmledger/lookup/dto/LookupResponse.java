package dev.moonjong.crmledger.lookup.dto;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.address.dto.Candidate;
import dev.moonjong.crmledger.building.dto.BuildingResult;
import dev.moonjong.crmledger.common.StatusInfo;
import dev.moonjong.crmledger.landuse.dto.LandUseResult;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/** /api/lookup 응답(계획서 7.2). raw 키: juso, getBrRecapTitleInfo, getBrTitleInfo, getLandUseAttr. */
public record LookupResponse(
        String requestId,
        OffsetDateTime checkedAt,
        StatusInfo status,
        LookupQuery query,
        Resolved resolved,
        List<Candidate> candidates,
        BuildingResult building,
        LandUseResult landUse,
        OfficialDocuments officialDocuments,
        Map<String, JsonNode> raw,
        long elapsedMs) {
}
