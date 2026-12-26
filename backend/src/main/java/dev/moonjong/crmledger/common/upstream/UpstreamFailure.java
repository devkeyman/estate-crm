package dev.moonjong.crmledger.common.upstream;

import dev.moonjong.crmledger.common.ServiceStatus;
import dev.moonjong.crmledger.common.StatusCode;

/** 외부 호출 실패 종류. */
public enum UpstreamFailure {
    NOT_CONFIGURED, AUTH_ERROR, RATE_LIMITED, TIMEOUT, ERROR, INVALID_INPUT;

    public StatusCode toStatusCode() {
        return switch (this) {
            case NOT_CONFIGURED -> StatusCode.CONFIG_ERROR;
            case AUTH_ERROR -> StatusCode.AUTH_ERROR;
            case RATE_LIMITED -> StatusCode.RATE_LIMITED;
            case TIMEOUT -> StatusCode.UPSTREAM_TIMEOUT;
            case ERROR -> StatusCode.UPSTREAM_ERROR;
            case INVALID_INPUT -> StatusCode.INVALID_INPUT;
        };
    }

    public ServiceStatus toServiceStatus() {
        return switch (this) {
            case NOT_CONFIGURED -> ServiceStatus.NOT_CONFIGURED;
            case AUTH_ERROR -> ServiceStatus.AUTH_ERROR;
            case RATE_LIMITED -> ServiceStatus.RATE_LIMITED;
            case TIMEOUT -> ServiceStatus.TIMEOUT;
            case ERROR, INVALID_INPUT -> ServiceStatus.ERROR;
        };
    }
}
