package dev.moonjong.crmledger.common;

/**
 * 즉시 중단이 맞는 경우(입력 오류, 자원 없음 등)에만 던지는 예외 계층(계획서 7.7).
 * 외부 API 실패는 예외 대신 UpstreamResult로 돌려 실패를 격리한다.
 */
public abstract class ApiException extends RuntimeException {

    private final StatusCode code;

    protected ApiException(StatusCode code, String message) {
        super(message == null ? code.defaultMessage() : message);
        this.code = code;
    }

    public StatusCode code() {
        return code;
    }

    public static class InvalidInputException extends ApiException {
        public InvalidInputException(String message) {
            super(StatusCode.INVALID_INPUT, message);
        }
    }

    public static class NotFoundException extends ApiException {
        public NotFoundException(String message) {
            super(StatusCode.NOT_FOUND, message);
        }
    }

    public static class TargetMismatchException extends ApiException {
        public TargetMismatchException(String message) {
            super(StatusCode.TARGET_MISMATCH, message);
        }
    }

    public static class RateLimitedException extends ApiException {
        public RateLimitedException(String message) {
            super(StatusCode.RATE_LIMITED, message);
        }
    }

    public static class AuthFailedException extends ApiException {
        public AuthFailedException(String message) {
            super(StatusCode.AUTH_ERROR, message);
        }
    }

    public static class UpstreamErrorException extends ApiException {
        public UpstreamErrorException(String message) {
            super(StatusCode.UPSTREAM_ERROR, message);
        }
    }

    public static class ConfigMissingException extends ApiException {
        public ConfigMissingException(String message) {
            super(StatusCode.CONFIG_ERROR, message);
        }
    }

    public static class UpstreamTimeoutException extends ApiException {
        public UpstreamTimeoutException(String message) {
            super(StatusCode.UPSTREAM_TIMEOUT, message);
        }
    }

    public static class ForbiddenException extends ApiException {
        public ForbiddenException(String message) {
            super(StatusCode.FORBIDDEN, message);
        }
    }
}
