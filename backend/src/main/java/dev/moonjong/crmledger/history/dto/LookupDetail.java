package dev.moonjong.crmledger.history.dto;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.building.dto.BuildingSummary;
import dev.moonjong.crmledger.common.ServiceStatus;
import dev.moonjong.crmledger.common.StatusCode;
import dev.moonjong.crmledger.history.LookupSource;
import dev.moonjong.crmledger.history.QueryType;
import dev.moonjong.crmledger.history.TitleKind;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/** 수집 이력 상세(api-contract.md 5장 LookupDetail = LookupRow 필드 + 상세 필드). */
public record LookupDetail(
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
        OffsetDateTime checkedAt,
        String buildingName,
        String zipCode,
        String admCd,
        String sigunguCd,
        String bjdongCd,
        String platGbCd,
        String bun,
        String ji,
        String isApartmentComplex,
        Boolean storageOk,
        List<CandidateRow> candidates,
        BuildingView building,
        LandUseView landUse,
        List<ApiCallView> apiCalls,
        Map<String, JsonNode> raw) {

    public record CandidateRow(Integer seq, String roadAddress, String jibunAddress, String buildingName,
                               String zipCode, String pnu, String admCd, String platGbCd, String bun, String ji) {
    }

    public record BuildingView(ServiceStatus status, String summaryBasis, String message, Integer excludedCount,
                               BuildingSummary summary, List<TitleView> titles) {
    }

    public record TitleView(TitleKind kind, String bldNm, String dongNm, String mainPurps, String platPlc,
                            String newPlatPlc, BigDecimal platArea, BigDecimal totArea, Integer grndFlrCnt,
                            Integer ugrndFlrCnt, String useAprDay) {
    }

    public record LandUseView(ServiceStatus status, String pnu, List<String> representative, String updatedAt,
                              String message, List<LandUseItemView> items) {
    }

    public record LandUseItemView(Integer seq, String name, String code, String cnflc, String updated) {
    }

    public record ApiCallView(String service, String operation, Integer httpStatus, String resultCode,
                              Integer itemCount, Integer elapsedMs, String errorCode, OffsetDateTime calledAt) {
    }
}
