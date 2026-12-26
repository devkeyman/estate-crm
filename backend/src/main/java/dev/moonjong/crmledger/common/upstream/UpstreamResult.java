package dev.moonjong.crmledger.common.upstream;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 외부 클라이언트의 정규화 결과(계획서 7.7). 성공이면 data, 실패면 failure 종류·결과 코드·메시지.
 * 원문(raw)은 성공·실패 모두 담는다.
 *
 * <p>결과는 Caffeine 캐시에 그대로 들어간다. 같은 인스턴스를 두 번째로 꺼내 쓰는 쪽은 실제 외부 호출을
 * 하지 않았으므로 {@link #claimCalls(Instant)}가 캐시 적중 기록을 돌려준다.
 */
public final class UpstreamResult<T> {

    private final T data;
    private final UpstreamFailure failure;
    private final String resultCode;
    private final String message;
    private final JsonNode raw;
    private final List<ApiCallRecord> calls;
    private final AtomicBoolean claimed = new AtomicBoolean(false);

    private UpstreamResult(T data, UpstreamFailure failure, String resultCode, String message,
                           JsonNode raw, List<ApiCallRecord> calls) {
        this.data = data;
        this.failure = failure;
        this.resultCode = resultCode;
        this.message = message;
        this.raw = raw;
        this.calls = calls == null ? List.of() : List.copyOf(calls);
    }

    public static <T> UpstreamResult<T> success(T data, String resultCode, JsonNode raw, List<ApiCallRecord> calls) {
        return new UpstreamResult<>(data, null, resultCode, null, raw, calls);
    }

    public static <T> UpstreamResult<T> failure(UpstreamFailure failure, String resultCode, String message,
                                                JsonNode raw, List<ApiCallRecord> calls) {
        return new UpstreamResult<>(null, failure, resultCode, message, raw, calls);
    }

    public static <T> UpstreamResult<T> notConfigured(String message) {
        return new UpstreamResult<>(null, UpstreamFailure.NOT_CONFIGURED, null, message, null, List.of());
    }

    /** future 안에서 예상하지 못한 예외가 났을 때(실패 격리용). */
    public static <T> UpstreamResult<T> unexpected(String service, String operation, Instant now) {
        ApiCallRecord rec = new ApiCallRecord(service, operation, null, null, null, 0, "INTERNAL_ERROR", now);
        return new UpstreamResult<>(null, UpstreamFailure.ERROR, null, "외부 응답 처리 중 내부 오류가 발생했습니다.",
                null, List.of(rec));
    }

    public boolean success() {
        return failure == null;
    }

    public T data() {
        return data;
    }

    public UpstreamFailure failure() {
        return failure;
    }

    public String resultCode() {
        return resultCode;
    }

    public String message() {
        return message;
    }

    public JsonNode raw() {
        return raw;
    }

    public List<ApiCallRecord> calls() {
        return calls;
    }

    /** 처음 꺼낸 쪽에는 실제 호출 기록을, 그다음부터는(캐시 적중) CACHE 기록을 돌려준다. */
    public List<ApiCallRecord> claimCalls(Instant now) {
        if (claimed.compareAndSet(false, true)) {
            return calls;
        }
        return calls.stream().map(c -> c.asCacheHit(now)).toList();
    }
}
