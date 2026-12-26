package dev.moonjong.crmledger.lookup;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.address.dto.Candidate;
import dev.moonjong.crmledger.building.dto.BuildingResult;
import dev.moonjong.crmledger.common.StatusInfo;
import dev.moonjong.crmledger.common.upstream.ApiCallRecord;
import dev.moonjong.crmledger.history.LookupSource;
import dev.moonjong.crmledger.history.QueryType;
import dev.moonjong.crmledger.landuse.dto.LandUseResult;
import dev.moonjong.crmledger.lookup.dto.Resolved;
import java.time.Instant;
import java.util.List;

/** 한 번의 조회를 저장하기 위한 묶음(LookupPersistenceService 입력). */
public record LookupRecord(
        String requestId,
        LookupSource source,
        Long propertyId,
        QueryType queryType,
        String queryText,
        Resolved resolved,
        List<Candidate> candidates,
        StatusInfo status,
        BuildingResult building,
        LandUseResult landUse,
        int elapsedMs,
        Instant checkedAt,
        JsonNode rawJuso,
        JsonNode rawRecap,
        JsonNode rawTitle,
        JsonNode rawLanduse,
        List<ApiCallRecord> calls) {
}
