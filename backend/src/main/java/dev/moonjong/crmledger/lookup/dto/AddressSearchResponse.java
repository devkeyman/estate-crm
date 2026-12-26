package dev.moonjong.crmledger.lookup.dto;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.address.dto.Candidate;
import dev.moonjong.crmledger.common.StatusInfo;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/** /api/address/search 응답(api-contract.md 2장). */
public record AddressSearchResponse(
        String requestId,
        OffsetDateTime checkedAt,
        StatusInfo status,
        Query query,
        List<Candidate> candidates,
        Map<String, JsonNode> raw) {

    public record Query(String q) {
    }
}
