package dev.moonjong.crmledger.history.dto;

import dev.moonjong.crmledger.common.ServiceStatus;
import dev.moonjong.crmledger.common.StatusCode;
import dev.moonjong.crmledger.common.Times;
import dev.moonjong.crmledger.history.LookupHistory;
import dev.moonjong.crmledger.history.LookupSource;
import dev.moonjong.crmledger.history.QueryType;
import java.time.OffsetDateTime;

/** 수집 이력 목록 행(api-contract.md 5장 LookupRow). */
public record LookupRow(
        Long id,
        String requestId,
        LookupSource source,
        Long propertyId,
        QueryType queryType,
        String queryText,
        String selectedPnu,
        String roadAddress,
        String jibunAddress,
        StatusCode statusCode,
        String statusMessage,
        ServiceStatus buildingStatus,
        ServiceStatus landUseStatus,
        Integer elapsedMs,
        OffsetDateTime checkedAt) {

    public static LookupRow of(LookupHistory h) {
        return new LookupRow(h.getId(), h.getRequestId(), h.getSource(), h.getPropertyId(), h.getQueryType(),
                h.getQueryText(), h.getSelectedPnu(), h.getRoadAddress(), h.getJibunAddress(), h.getStatusCode(),
                h.getStatusMessage(), h.getBuildingStatus(), h.getLandUseStatus(), h.getElapsedMs(),
                Times.kst(h.getCheckedAt()));
    }
}
