package dev.moonjong.crmledger.building.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.common.ServiceStatus;
import java.util.List;
import java.util.Map;

/**
 * 건축물대장 정규화 결과(계획서 6.2). /api/lookup 안에서는 raw를 생략(null → 키 없음)하고 최상위 raw에 원문을 둔다.
 */
public record BuildingResult(
        ServiceStatus status,
        String source,
        String summaryBasis,
        BuildingSummary summary,
        List<BuildingTitleRow> titles,
        List<BuildingTitleRow> recap,
        String message,
        int excludedCount,
        List<String> warnings,
        @JsonInclude(JsonInclude.Include.NON_NULL) Map<String, JsonNode> raw) {

    public static final String SOURCE = "국토교통부_건축HUB_건축물대장정보 서비스 (15134735)";

    public BuildingResult withoutRaw() {
        return new BuildingResult(status, source, summaryBasis, summary, titles, recap, message, excludedCount,
                warnings, null);
    }
}
