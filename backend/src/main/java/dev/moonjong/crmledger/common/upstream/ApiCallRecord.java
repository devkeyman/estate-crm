package dev.moonjong.crmledger.common.upstream;

import java.time.Instant;

/**
 * 외부 호출 1건의 기록(api_call_log 한 행). 키·요청 URL·원문 본문은 담지 않는다.
 * resultCode가 CACHE이면 캐시 적중으로 실제 외부 호출이 없었다는 뜻이다.
 */
public record ApiCallRecord(
        String service,
        String operation,
        Integer httpStatus,
        String resultCode,
        Integer itemCount,
        int elapsedMs,
        String errorCode,
        Instant calledAt) {

    public static final String CACHE_HIT = "CACHE";

    public ApiCallRecord asCacheHit(Instant now) {
        return new ApiCallRecord(service, operation, null, CACHE_HIT, itemCount, 0, null, now);
    }
}
