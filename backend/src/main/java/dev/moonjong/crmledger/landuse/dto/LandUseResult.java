package dev.moonjong.crmledger.landuse.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.common.ServiceStatus;
import java.util.List;

/** 토지이용계획 정규화 결과(계획서 6.3). /api/lookup 안에서는 raw를 생략한다. */
public record LandUseResult(
        ServiceStatus status,
        String source,
        String pnu,
        List<LandUseItemRow> items,
        List<String> representative,
        List<String> included,
        List<String> conflict,
        String updatedAt,
        String message,
        List<String> warnings,
        @JsonInclude(JsonInclude.Include.NON_NULL) JsonNode raw) {

    public static final String SOURCE = "VWorld 국가중점데이터 토지이용계획 속성조회 (15123973 연계)";

    public LandUseResult withoutRaw() {
        return new LandUseResult(status, source, pnu, items, representative, included, conflict, updatedAt, message,
                warnings, null);
    }
}
