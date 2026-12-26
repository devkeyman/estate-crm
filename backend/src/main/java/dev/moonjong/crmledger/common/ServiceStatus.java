package dev.moonjong.crmledger.common;

/** 서비스별 상태 building.status / land_use.status (계획서 6.4(2)). */
public enum ServiceStatus {
    OK, NOT_FOUND, MISMATCH, AUTH_ERROR, RATE_LIMITED, TIMEOUT, ERROR, NOT_CONFIGURED;

    public boolean isFailure() {
        return this != OK && this != NOT_FOUND && this != MISMATCH;
    }

    /** 단독 조회(/api/building, /api/land-use)의 전체 상태 코드 변환(api-contract.md 2장). */
    public StatusCode toStatusCode() {
        return switch (this) {
            case OK -> StatusCode.OK;
            case NOT_FOUND -> StatusCode.NOT_FOUND;
            case MISMATCH -> StatusCode.TARGET_MISMATCH;
            case AUTH_ERROR -> StatusCode.AUTH_ERROR;
            case RATE_LIMITED -> StatusCode.RATE_LIMITED;
            case TIMEOUT -> StatusCode.UPSTREAM_TIMEOUT;
            case ERROR -> StatusCode.UPSTREAM_ERROR;
            case NOT_CONFIGURED -> StatusCode.CONFIG_ERROR;
        };
    }
}
