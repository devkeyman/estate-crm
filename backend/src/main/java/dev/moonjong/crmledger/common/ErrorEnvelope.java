package dev.moonjong.crmledger.common;

import java.time.OffsetDateTime;

/** 오류 응답 봉투: {"request_id","checked_at","status":{"code","message"}} */
public record ErrorEnvelope(String requestId, OffsetDateTime checkedAt, StatusInfo status) {
}
