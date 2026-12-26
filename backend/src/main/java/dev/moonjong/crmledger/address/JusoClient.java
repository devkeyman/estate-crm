package dev.moonjong.crmledger.address;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.common.upstream.ApiCallRecord;
import dev.moonjong.crmledger.common.upstream.HttpFetcher;
import dev.moonjong.crmledger.common.upstream.HttpOutcome;
import dev.moonjong.crmledger.common.upstream.JsonBodies;
import dev.moonjong.crmledger.common.upstream.UpstreamFailure;
import dev.moonjong.crmledger.common.upstream.UpstreamResult;
import dev.moonjong.crmledger.config.AppProperties;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

/** 행정안전부 도로명주소 검색 API(15057017) 클라이언트(계획서 4.2). */
@Component
public class JusoClient {

    public static final String SERVICE = "JUSO";
    public static final String OPERATION = "addrLinkApi";
    private static final Logger log = LoggerFactory.getLogger(JusoClient.class);

    private final RestClient restClient;
    private final HttpFetcher fetcher;
    private final AppProperties.Juso props;
    private final Clock clock;

    public JusoClient(@Qualifier("jusoRestClient") RestClient restClient, HttpFetcher fetcher,
                      AppProperties props, Clock clock) {
        this.restClient = restClient;
        this.fetcher = fetcher;
        this.props = props.juso();
        this.clock = clock;
    }

    public boolean configured() {
        return props.configured();
    }

    public UpstreamResult<JusoSearchData> search(String keyword, int countPerPage) {
        if (!props.configured()) {
            return UpstreamResult.notConfigured("주소 검색 API 키(JUSO_CONFM_KEY)가 설정되지 않았습니다.");
        }
        URI uri = UriComponentsBuilder.fromUriString(props.baseUrl())
                .path("/addrlink/addrLinkApi.do")
                .queryParam("confmKey", "{confmKey}")
                .queryParam("currentPage", "1")
                .queryParam("countPerPage", "{count}")
                .queryParam("keyword", "{keyword}")
                .queryParam("resultType", "json")
                .queryParam("hstryYn", "N")
                .queryParam("addInfoYn", "N")
                .encode()
                .buildAndExpand(Map.of("confmKey", props.confmKey(), "count", countPerPage, "keyword", keyword))
                .toUri();
        Instant calledAt = Instant.now(clock);
        HttpOutcome out = fetcher.get(restClient, uri);
        UpstreamResult<JusoSearchData> result = interpret(out, calledAt);
        log.info("upstream service={} op={} http={} result={} failure={} ms={}", SERVICE, OPERATION,
                out.httpStatus(), result.resultCode(), result.failure(), out.elapsedMs());
        return result;
    }

    static UpstreamResult<JusoSearchData> interpret(HttpOutcome out, Instant calledAt) {
        if (out.transportError()) {
            UpstreamFailure f = out.timeout() ? UpstreamFailure.TIMEOUT : UpstreamFailure.ERROR;
            String msg = out.timeout() ? "주소 검색 API 응답 시간이 초과됐습니다." : "주소 검색 API에 연결하지 못했습니다.";
            return fail(f, null, msg, null, out, calledAt);
        }
        JsonNode body = JsonBodies.parse(out.body());
        JsonNode raw = JsonBodies.rawOf(out.body(), body);
        if (!out.is2xx()) {
            UpstreamFailure f = switch (out.httpStatus()) {
                case 401, 403 -> UpstreamFailure.AUTH_ERROR;
                case 429 -> UpstreamFailure.RATE_LIMITED;
                default -> UpstreamFailure.ERROR;
            };
            return fail(f, "HTTP_" + out.httpStatus(), "주소 검색 API가 HTTP " + out.httpStatus() + "을 반환했습니다.",
                    raw, out, calledAt);
        }
        JsonNode common = body == null ? null : body.path("results").path("common");
        if (common == null || common.isMissingNode()) {
            return fail(UpstreamFailure.ERROR, null, "주소 검색 API 응답 형식을 해석하지 못했습니다.", raw, out, calledAt);
        }
        String errorCode = JsonBodies.text(common, "errorCode");
        String errorMessage = JsonBodies.text(common, "errorMessage");
        if (errorCode != null && !"0".equals(errorCode)) {
            return switch (errorCode) {
                case "E0001" -> fail(UpstreamFailure.AUTH_ERROR, errorCode,
                        "주소 검색 API 승인키가 올바르지 않습니다(E0001).", raw, out, calledAt);
                case "E0005", "E0006" -> fail(UpstreamFailure.INVALID_INPUT, errorCode,
                        "시·도·시군구·도로명까지 입력해 주세요", raw, out, calledAt);
                default -> fail(UpstreamFailure.ERROR, errorCode,
                        "주소 검색 API 오류(" + errorCode + (errorMessage == null ? "" : " " + errorMessage) + ")",
                        raw, out, calledAt);
            };
        }
        Integer total = JsonBodies.intValue(common.get("totalCount"));
        if (total == null) {
            return fail(UpstreamFailure.ERROR, errorCode, "주소 검색 결과 건수를 해석하지 못했습니다.", raw, out, calledAt);
        }
        List<JusoItem> items = JsonBodies.asList(body.path("results").get("juso")).stream()
                .map(JusoItem::from).toList();
        ApiCallRecord rec = new ApiCallRecord(SERVICE, OPERATION, out.httpStatus(), errorCode, total,
                out.elapsedMs(), null, calledAt);
        return UpstreamResult.success(new JusoSearchData(total, items), errorCode, raw, List.of(rec));
    }

    private static UpstreamResult<JusoSearchData> fail(UpstreamFailure f, String code, String msg, JsonNode raw,
                                                HttpOutcome out, Instant calledAt) {
        ApiCallRecord rec = new ApiCallRecord(SERVICE, OPERATION, out.httpStatus(), code, null, out.elapsedMs(),
                f.toStatusCode().name(), calledAt);
        return UpstreamResult.failure(f, code, msg, raw, List.of(rec));
    }
}
