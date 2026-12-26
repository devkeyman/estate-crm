package dev.moonjong.crmledger.lookup;

import static dev.moonjong.crmledger.common.ServiceStatus.AUTH_ERROR;
import static dev.moonjong.crmledger.common.ServiceStatus.ERROR;
import static dev.moonjong.crmledger.common.ServiceStatus.MISMATCH;
import static dev.moonjong.crmledger.common.ServiceStatus.NOT_CONFIGURED;
import static dev.moonjong.crmledger.common.ServiceStatus.NOT_FOUND;
import static dev.moonjong.crmledger.common.ServiceStatus.OK;
import static dev.moonjong.crmledger.common.ServiceStatus.RATE_LIMITED;
import static dev.moonjong.crmledger.common.ServiceStatus.TIMEOUT;
import static org.assertj.core.api.Assertions.assertThat;

import dev.moonjong.crmledger.common.ServiceStatus;
import dev.moonjong.crmledger.common.StatusCode;
import dev.moonjong.crmledger.common.StatusInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** 계획서 6.4(2) 전체 상태 계산 규칙. */
class LookupStatusCalculatorTest {

    private static StatusCode calc(ServiceStatus b, ServiceStatus l) {
        return LookupStatusCalculator.calculate(b, "b", l, "l").code();
    }

    @Test
    void 둘_다_OK면_OK() {
        StatusInfo s = LookupStatusCalculator.calculate(OK, null, OK, null);
        assertThat(s.code()).isEqualTo(StatusCode.OK);
        assertThat(s.message()).isEqualTo("건축물대장과 토지이용계획을 모두 조회했습니다.");
    }

    @ParameterizedTest
    @CsvSource({"OK,NOT_FOUND", "NOT_FOUND,OK", "OK,ERROR", "TIMEOUT,OK", "OK,AUTH_ERROR", "NOT_CONFIGURED,OK",
            "OK,RATE_LIMITED", "NOT_FOUND,ERROR", "TIMEOUT,NOT_FOUND"})
    void 한쪽이_답했고_다른쪽이_NOT_FOUND_또는_오류면_PARTIAL(ServiceStatus b, ServiceStatus l) {
        assertThat(calc(b, l)).isEqualTo(StatusCode.PARTIAL);
    }

    @ParameterizedTest
    @CsvSource({"MISMATCH,OK", "OK,MISMATCH", "MISMATCH,ERROR", "NOT_FOUND,MISMATCH", "MISMATCH,MISMATCH"})
    void 하나라도_MISMATCH면_TARGET_MISMATCH(ServiceStatus b, ServiceStatus l) {
        assertThat(calc(b, l)).isEqualTo(StatusCode.TARGET_MISMATCH);
        assertThat(StatusCode.TARGET_MISMATCH.httpStatus()).isEqualTo(409);
    }

    @Test
    void 둘_다_NOT_FOUND면_PARTIAL과_안내문구() {
        StatusInfo s = LookupStatusCalculator.calculate(NOT_FOUND, null, NOT_FOUND, null);
        assertThat(s.code()).isEqualTo(StatusCode.PARTIAL);
        assertThat(s.message()).isEqualTo("조회된 대장과 토지이용계획이 없습니다");
    }

    @Test
    void 둘_다_인증_설정_오류면_해당_코드() {
        assertThat(calc(AUTH_ERROR, AUTH_ERROR)).isEqualTo(StatusCode.AUTH_ERROR);
        assertThat(calc(NOT_CONFIGURED, NOT_CONFIGURED)).isEqualTo(StatusCode.CONFIG_ERROR);
        assertThat(calc(NOT_CONFIGURED, AUTH_ERROR)).isEqualTo(StatusCode.CONFIG_ERROR);
    }

    @Test
    void 둘_다_오류면_우선순위가_높은_코드() {
        assertThat(calc(TIMEOUT, ERROR)).isEqualTo(StatusCode.UPSTREAM_TIMEOUT);
        assertThat(calc(ERROR, ERROR)).isEqualTo(StatusCode.UPSTREAM_ERROR);
        assertThat(calc(ERROR, RATE_LIMITED)).isEqualTo(StatusCode.RATE_LIMITED);
        assertThat(calc(AUTH_ERROR, TIMEOUT)).isEqualTo(StatusCode.AUTH_ERROR);
    }

    @Test
    void 상태코드_HTTP_매핑() {
        assertThat(StatusCode.OK.httpStatus()).isEqualTo(200);
        assertThat(StatusCode.PARTIAL.httpStatus()).isEqualTo(200);
        assertThat(StatusCode.NEED_SELECTION.httpStatus()).isEqualTo(200);
        assertThat(StatusCode.NOT_FOUND.httpStatus()).isEqualTo(404);
        assertThat(StatusCode.INVALID_INPUT.httpStatus()).isEqualTo(400);
        assertThat(StatusCode.CONFIG_ERROR.httpStatus()).isEqualTo(503);
        assertThat(StatusCode.AUTH_ERROR.httpStatus()).isEqualTo(502);
        assertThat(StatusCode.RATE_LIMITED.httpStatus()).isEqualTo(429);
        assertThat(StatusCode.UPSTREAM_TIMEOUT.httpStatus()).isEqualTo(504);
        assertThat(StatusCode.UPSTREAM_ERROR.httpStatus()).isEqualTo(502);
        assertThat(StatusCode.INTERNAL_ERROR.httpStatus()).isEqualTo(500);
        assertThat(StatusCode.FORBIDDEN.httpStatus()).isEqualTo(403);
    }
}
