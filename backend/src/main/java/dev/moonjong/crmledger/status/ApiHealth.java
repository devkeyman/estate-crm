package dev.moonjong.crmledger.status;

/** API 상태(api_status_snapshot.status). UNKNOWN은 점검 기록이 없을 때 응답에서만 쓴다. */
public enum ApiHealth {
    UP, DOWN, DEGRADED, CONFIG_MISSING, UNKNOWN
}
