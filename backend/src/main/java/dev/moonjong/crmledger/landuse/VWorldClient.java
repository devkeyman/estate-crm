package dev.moonjong.crmledger.landuse;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * VWorld 국가중점데이터 getLandUseAttr 클라이언트(계획서 4.4).
 * 방어적 파싱: 루트 키 이름이 달라도 field 배열을 재귀로 찾고, 객체 1개면 리스트로 감싸고, totalCount 문자열을 정수로 본다.
 * HTTP 200이어도 resultCode 또는 error 노드를 확인한다.
 */
@Component
public class VWorldClient {

    public static final String SERVICE = "VWORLD";
    public static final String OPERATION = "getLandUseAttr";
    static final int NUM_OF_ROWS = 100;
    static final int MAX_PAGES = 10;
    private static final Logger log = LoggerFactory.getLogger(VWorldClient.class);
    private static final Set<String> SUCCESS_CODES = Set.of("", "0", "00", "OK", "NORMAL", "INFO-000");

    private final RestClient restClient;
    private final HttpFetcher fetcher;
    private final AppProperties.Vworld props;
    private final Clock clock;

    public VWorldClient(@Qualifier("vworldRestClient") RestClient restClient, HttpFetcher fetcher,
                        AppProperties props, Clock clock) {
        this.restClient = restClient;
        this.fetcher = fetcher;
        this.props = props.vworld();
        this.clock = clock;
    }

    public boolean configured() {
        return props.configured();
    }

    public UpstreamResult<List<JsonNode>> fetch(String pnu) {
        return fetch(pnu, MAX_PAGES);
    }

    public UpstreamResult<List<JsonNode>> fetch(String pnu, int maxPages) {
        if (!props.configured()) {
            return UpstreamResult.notConfigured("VWorld API 키(VWORLD_API_KEY)가 설정되지 않았습니다.");
        }
        List<JsonNode> items = new ArrayList<>();
        List<JsonNode> pages = new ArrayList<>();
        List<ApiCallRecord> calls = new ArrayList<>();
        String lastCode = null;
        for (int page = 1; page <= maxPages; page++) {
            Instant calledAt = Instant.now(clock);
            HttpOutcome out = fetcher.get(restClient, uri(pnu, page));
            PageResult pr = interpret(out);
            log.info("upstream service={} op={} page={} http={} result={} failure={} count={} ms={}", SERVICE,
                    OPERATION, page, out.httpStatus(), pr.resultCode, pr.failure, pr.items.size(), out.elapsedMs());
            calls.add(new ApiCallRecord(SERVICE, OPERATION, out.httpStatus(), pr.resultCode,
                    pr.failure == null ? pr.totalCount : null, out.elapsedMs(),
                    pr.failure == null ? null : pr.failure.toStatusCode().name(), calledAt));
            if (pr.raw != null) {
                pages.add(pr.raw);
            }
            if (pr.failure != null) {
                return UpstreamResult.failure(pr.failure, pr.resultCode, pr.message, rawOf(pages), calls);
            }
            lastCode = pr.resultCode;
            items.addAll(pr.items);
            if (pr.items.isEmpty() || pr.totalCount == null || items.size() >= pr.totalCount) {
                break;
            }
        }
        return UpstreamResult.success(List.copyOf(items), lastCode, rawOf(pages), calls);
    }

    private static JsonNode rawOf(List<JsonNode> pages) {
        if (pages.isEmpty()) {
            return null;
        }
        if (pages.size() == 1) {
            return pages.get(0);
        }
        ArrayNode arr = JsonNodeFactory.instance.arrayNode();
        pages.forEach(arr::add);
        return arr;
    }

    private URI uri(String pnu, int page) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("key", props.apiKey());
        vars.put("pnu", pnu);
        vars.put("pageNo", page);
        vars.put("domain", props.domain() == null ? "" : props.domain());
        return UriComponentsBuilder.fromUriString(props.baseUrl())
                .path("/ned/data/getLandUseAttr")
                .queryParam("key", "{key}")
                .queryParam("pnu", "{pnu}")
                .queryParam("format", "json")
                .queryParam("numOfRows", NUM_OF_ROWS)
                .queryParam("pageNo", "{pageNo}")
                .queryParam("domain", "{domain}")
                .encode()
                .buildAndExpand(vars)
                .toUri();
    }

    record PageResult(UpstreamFailure failure, String resultCode, String message, Integer totalCount,
                      List<JsonNode> items, JsonNode raw) {
    }

    static PageResult interpret(HttpOutcome out) {
        if (out.transportError()) {
            UpstreamFailure f = out.timeout() ? UpstreamFailure.TIMEOUT : UpstreamFailure.ERROR;
            String msg = out.timeout() ? "VWorld 응답 시간이 초과됐습니다." : "VWorld에 연결하지 못했습니다.";
            return new PageResult(f, null, msg, null, List.of(), null);
        }
        JsonNode body = JsonBodies.parse(out.body());
        JsonNode raw = JsonBodies.rawOf(out.body(), body);
        if (body != null) {
            String code = findErrorCode(body);
            if (code != null) {
                Classified c = classify(code);
                if (c == Classified.NOT_FOUND) {
                    return new PageResult(null, code, null, 0, List.of(), raw);
                }
                if (c != Classified.SUCCESS) {
                    UpstreamFailure f = switch (c) {
                        case AUTH -> UpstreamFailure.AUTH_ERROR;
                        case RATE -> UpstreamFailure.RATE_LIMITED;
                        default -> UpstreamFailure.ERROR;
                    };
                    return new PageResult(f, code, "VWorld 오류(" + code + ")", null, List.of(), raw);
                }
            }
        }
        if (!out.is2xx()) {
            UpstreamFailure f = switch (out.httpStatus()) {
                case 401, 403 -> UpstreamFailure.AUTH_ERROR;
                case 429 -> UpstreamFailure.RATE_LIMITED;
                default -> UpstreamFailure.ERROR;
            };
            return new PageResult(f, "HTTP_" + out.httpStatus(), "VWorld가 HTTP " + out.httpStatus() + "을 반환했습니다.",
                    null, List.of(), raw);
        }
        if (body == null || !body.isContainerNode()) {
            return new PageResult(UpstreamFailure.ERROR, null, "VWorld 응답 형식을 해석하지 못했습니다.", null, List.of(), raw);
        }
        JsonNode parent = findParentOf(body, "field");
        if (parent == null) {
            // field 없음 → 자료 없음(NOT_FOUND)
            return new PageResult(null, null, null, 0, List.of(), raw);
        }
        List<JsonNode> items = JsonBodies.asList(parent.get("field"));
        Integer total = JsonBodies.intValue(parent.get("totalCount"));
        return new PageResult(null, null, null, total == null ? items.size() : total, items, raw);
    }

    enum Classified { SUCCESS, NOT_FOUND, AUTH, RATE, ERROR }

    static Classified classify(String code) {
        String c = code.trim().toUpperCase();
        if (SUCCESS_CODES.contains(c)) {
            return Classified.SUCCESS;
        }
        return switch (c) {
            case "21", "INVALID_KEY", "22", "INCORRECT_KEY", "23", "UNAVAILABLE_KEY" -> Classified.AUTH;
            case "24", "OVER_REQUEST_LIMIT" -> Classified.RATE;
            case "44", "NOT_FOUND" -> Classified.NOT_FOUND;
            default -> Classified.ERROR;
        };
    }

    /** error.code, resultCode, response.status(ERROR/NOT_FOUND) 중 먼저 보이는 값. 없으면 null. */
    static String findErrorCode(JsonNode root) {
        Deque<JsonNode> queue = new ArrayDeque<>();
        queue.add(root);
        int guard = 0;
        while (!queue.isEmpty() && guard++ < 10_000) {
            JsonNode n = queue.poll();
            if (n.isObject()) {
                JsonNode error = n.get("error");
                if (error != null && error.isObject()) {
                    String code = JsonBodies.text(error, "code");
                    if (code != null && !code.isEmpty()) {
                        return code;
                    }
                }
                String resultCode = JsonBodies.text(n, "resultCode");
                if (resultCode != null && !resultCode.isEmpty()) {
                    return resultCode;
                }
                String status = JsonBodies.text(n, "status");
                if ("NOT_FOUND".equalsIgnoreCase(status) || "ERROR".equalsIgnoreCase(status)) {
                    return status.toUpperCase();
                }
                for (Map.Entry<String, JsonNode> e : n.properties()) {
                    if (e.getValue().isObject()) {
                        queue.add(e.getValue());
                    }
                }
            }
        }
        return null;
    }

    /** key를 직접 가진 객체를 너비 우선으로 찾는다(field 배열 안으로는 내려가지 않는다). */
    static JsonNode findParentOf(JsonNode root, String key) {
        Deque<JsonNode> queue = new ArrayDeque<>();
        queue.add(root);
        int guard = 0;
        while (!queue.isEmpty() && guard++ < 10_000) {
            JsonNode n = queue.poll();
            if (n.isObject()) {
                if (n.has(key)) {
                    return n;
                }
                n.elements().forEachRemaining(queue::add);
            } else if (n.isArray()) {
                n.elements().forEachRemaining(queue::add);
            }
        }
        return null;
    }
}
