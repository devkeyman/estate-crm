package dev.moonjong.crmledger.common;

import java.time.OffsetDateTime;

/** 매물·백오피스 성공 봉투: {"request_id","checked_at","status","data"} (api-contract.md 3장) */
public record ApiResponse<T>(String requestId, OffsetDateTime checkedAt, StatusInfo status, T data) {
}
