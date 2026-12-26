package dev.moonjong.crmledger.common;

/**
 * 전체 상태 코드(계획서 6.4(1) + INTERNAL_ERROR, api-contract.md의 FORBIDDEN).
 */
public enum StatusCode {
    OK(200, "정상 처리했습니다."),
    PARTIAL(200, "일부만 조회됐습니다."),
    NEED_SELECTION(200, "주소 후보가 여러 건입니다. 하나를 선택해 주세요."),
    NOT_FOUND(404, "주소를 찾지 못했습니다."),
    TARGET_MISMATCH(409, "요청한 필지와 응답이 달라 결과를 표시하지 않습니다."),
    INVALID_INPUT(400, "입력값을 확인해 주세요."),
    FORBIDDEN(403, "관리자 토큰이 없거나 일치하지 않습니다."),
    CONFIG_ERROR(503, "데모 설정 필요(관리자): 외부 API 키가 설정되지 않았습니다."),
    AUTH_ERROR(502, "외부 API 인증에 실패했습니다. 관리자에게 API 키 설정 확인을 요청해 주세요."),
    RATE_LIMITED(429, "외부 API 호출 한도에 걸렸습니다. 잠시 후 다시 시도해 주세요."),
    UPSTREAM_TIMEOUT(504, "외부 API 응답이 지연되고 있습니다. 잠시 후 다시 시도해 주세요."),
    UPSTREAM_ERROR(502, "외부 API 응답에 오류가 있습니다."),
    INTERNAL_ERROR(500, "서버 내부 오류가 발생했습니다. 화면의 request_id를 관리자에게 알려 주세요.");

    private final int httpStatus;
    private final String defaultMessage;

    StatusCode(int httpStatus, String defaultMessage) {
        this.httpStatus = httpStatus;
        this.defaultMessage = defaultMessage;
    }

    public int httpStatus() {
        return httpStatus;
    }

    public String defaultMessage() {
        return defaultMessage;
    }
}
