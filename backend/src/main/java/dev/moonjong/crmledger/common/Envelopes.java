package dev.moonjong.crmledger.common;

import java.time.Clock;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

/** 봉투 조립 도우미. request_id는 RequestIdFilter가 MDC에 넣은 값을 쓴다. */
@Component
public class Envelopes {

    private final Clock clock;

    public Envelopes(Clock clock) {
        this.clock = clock;
    }

    public <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(RequestIds.current(), Times.now(clock), StatusInfo.of(StatusCode.OK), data);
    }

    public <T> ResponseEntity<ApiResponse<T>> status(HttpStatus http, T data) {
        return ResponseEntity.status(http).body(ok(data));
    }

    public ErrorEnvelope error(StatusCode code, String message) {
        return new ErrorEnvelope(RequestIds.current(), Times.now(clock), StatusInfo.of(code, message));
    }
}
