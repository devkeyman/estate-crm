package dev.moonjong.crmledger.property.dto;

import dev.moonjong.crmledger.common.StatusCode;
import java.time.OffsetDateTime;

/** 매물 응답(api-contract.md 4장). */
public record PropertyView(
        Long id,
        String name,
        String address,
        String dongHo,
        String memo,
        String pnu,
        String roadAddress,
        String jibunAddress,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        LastLookup lastLookup) {

    public record LastLookup(Long id, StatusCode statusCode, OffsetDateTime checkedAt) {
    }
}
