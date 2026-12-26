package dev.moonjong.crmledger.building;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import dev.moonjong.crmledger.address.ParcelKey;
import dev.moonjong.crmledger.common.upstream.ApiCallRecord;
import dev.moonjong.crmledger.common.upstream.HttpFetcher;
import dev.moonjong.crmledger.common.upstream.HttpOutcome;
import dev.moonjong.crmledger.common.upstream.JsonBodies;
import dev.moonjong.crmledger.common.upstream.UpstreamFailure;
import dev.moonjong.crmledger.common.upstream.UpstreamResult;
import dev.moonjong.crmledger.config.AppProperties;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * 국토교통부 건축HUB 건축물대장정보 서비스(15134735) 클라이언트(계획서 4.3).
 * 파싱 함정: items가 "" 또는 {"item":[]}(0건), item이 객체 1개(1건), HTTP 200인데 resultCode가 00이 아님,
 * 인증 오류는 OpenAPI_ServiceResponse 봉투(JSON 또는 XML)로 온다.
 */
@Component
public class BuildingHubClient {

    public static final String SERVICE = "BUILDING_HUB";
    public static final String OP_RECAP = "getBrRecapTitleInfo";
    public static final String OP_TITLE = "getBrTitleInfo";
    static final int NUM_OF_ROWS = 100;
    static final int MAX_PAGES = 10;
    private static final Logger log = LoggerFactory.getLogger(BuildingHubClient.class);
    private static final Pattern XML_REASON = Pattern.compile("<returnReasonCode>\\s*(\\d+)\\s*</returnReasonCode>");
    private static final Pattern XML_ERRMSG = Pattern.compile("<errMsg>\\s*([^<]*)</errMsg>");

    private final RestClient restClient;
    private final HttpFetcher fetcher;
    private final AppProperties.BuildingHub props;
    private final Clock clock;

    public BuildingHubClient(@Qualifier("buildingHubRestClient") RestClient restClient, HttpFetcher fetcher,
                             AppProperties props, Clock clock) {
        this.restClient = restClient;
        this.fetcher = fetcher;
        this.props = props.buildingHub();
        this.clock = clock;
    }

    public boolean configured() {
        return props.configured();
    }

    /** 오퍼레이션 1개를 조회한다. totalCount가 numOfRows를 넘으면 pageNo를 올려 이어 받는다. */
    public UpstreamResult<List<JsonNode>> fetch(String operation, ParcelKey parcel) {
        return fetch(operation, parcel, MAX_PAGES);
    }

    public UpstreamResult<List<JsonNode>> fetch(String operation, ParcelKey parcel, int maxPages) {
        if (!props.configured()) {
            return UpstreamResult.notConfigured("건축HUB API 키(DATA_GO_KR_API_KEY)가 설정되지 않았습니다.");
        }
        List<JsonNode> items = new ArrayList<>();
        List<JsonNode> pages = new ArrayList<>();
        List<ApiCallRecord> calls = new ArrayList<>();
        String lastCode = null;
        for (int page = 1; page <= maxPages; page++) {
            Instant calledAt = Instant.now(clock);
            HttpOutcome out = fetcher.get(restClient, uri(operation, parcel, page));
            PageResult pr = interpret(out);
            log.info("upstream service={} op={} page={} http={} result={} failure={} count={} ms={}", SERVICE,
                    operation, page, out.httpStatus(), pr.resultCode, pr.failure, pr.items.size(), out.elapsedMs());
            calls.add(new ApiCallRecord(SERVICE, operation, out.httpStatus(), pr.resultCode,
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

    private URI uri(String operation, ParcelKey p, int page) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("serviceKey", props.serviceKey());
        vars.put("sigunguCd", p.sigunguCd());
        vars.put("bjdongCd", p.bjdongCd());
        vars.put("platGbCd", p.platGbCd());
        vars.put("bun", p.bun());
        vars.put("ji", p.ji());
        vars.put("pageNo", page);
        return UriComponentsBuilder.fromUriString(props.baseUrl())
                .path("/" + operation)
                .queryParam("serviceKey", "{serviceKey}")
                .queryParam("sigunguCd", "{sigunguCd}")
                .queryParam("bjdongCd", "{bjdongCd}")
                .queryParam("platGbCd", "{platGbCd}")
                .queryParam("bun", "{bun}")
                .queryParam("ji", "{ji}")
                .queryParam("numOfRows", NUM_OF_ROWS)
                .queryParam("pageNo", "{pageNo}")
                .queryParam("_type", "json")
                .encode()
                .buildAndExpand(vars)
                .toUri();
    }

    record PageResult(UpstreamFailure failure, String resultCode, String message, Integer totalCount,
                      List<JsonNode> items, JsonNode raw) {
    }

    /** 한 페이지 응답 해석(테스트 대상). */
    static PageResult interpret(HttpOutcome out) {
        if (out.transportError()) {
            UpstreamFailure f = out.timeout() ? UpstreamFailure.TIMEOUT : UpstreamFailure.ERROR;
            String msg = out.timeout() ? "건축HUB 응답 시간이 초과됐습니다." : "건축HUB에 연결하지 못했습니다.";
            return new PageResult(f, null, msg, null, List.of(), null);
        }
        JsonNode body = JsonBodies.parse(out.body());
        JsonNode raw = JsonBodies.rawOf(out.body(), body);

        // 4. 인증 오류 봉투(JSON 또는 XML). HTTP 상태와 무관하게 먼저 본다.
        String reason = null;
        String errMsg = null;
        if (body != null && body.has("OpenAPI_ServiceResponse")) {
            JsonNode h = body.path("OpenAPI_ServiceResponse").path("cmmMsgHeader");
            reason = JsonBodies.text(h, "returnReasonCode");
            errMsg = JsonBodies.text(h, "errMsg");
        } else if (body == null && out.body() != null) {
            String text = new String(out.body(), StandardCharsets.UTF_8);
            Matcher m = XML_REASON.matcher(text);
            if (m.find()) {
                reason = m.group(1);
                Matcher em = XML_ERRMSG.matcher(text);
                errMsg = em.find() ? em.group(1).trim() : null;
            }
        }
        if (reason != null) {
            UpstreamFailure f = switch (reason) {
                case "20", "30", "31", "32", "33" -> UpstreamFailure.AUTH_ERROR;
                case "22" -> UpstreamFailure.RATE_LIMITED;
                default -> UpstreamFailure.ERROR;
            };
            String msg = "건축HUB 오류(" + reason + (errMsg == null ? "" : " " + errMsg) + ")";
            return new PageResult(f, reason, msg, null, List.of(), raw);
        }
        if (!out.is2xx()) {
            UpstreamFailure f = switch (out.httpStatus()) {
                case 401, 403 -> UpstreamFailure.AUTH_ERROR;
                case 429 -> UpstreamFailure.RATE_LIMITED;
                default -> UpstreamFailure.ERROR;
            };
            return new PageResult(f, "HTTP_" + out.httpStatus(), "건축HUB가 HTTP " + out.httpStatus() + "을 반환했습니다.",
                    null, List.of(), raw);
        }
        JsonNode response = body == null ? null : body.get("response");
        if (response == null || !response.isObject()) {
            return new PageResult(UpstreamFailure.ERROR, null, "건축HUB 응답 형식을 해석하지 못했습니다.", null, List.of(), raw);
        }
        // 3. HTTP 200이어도 resultCode가 00이 아니면 오류. 03(NODATA)은 0건으로 본다.
        String resultCode = JsonBodies.text(response.path("header"), "resultCode");
        String resultMsg = JsonBodies.text(response.path("header"), "resultMsg");
        if (resultCode != null && !"00".equals(resultCode) && !"0".equals(resultCode)) {
            if ("03".equals(resultCode)) {
                return new PageResult(null, resultCode, null, 0, List.of(), raw);
            }
            UpstreamFailure f = switch (resultCode) {
                case "20", "30", "31", "32", "33" -> UpstreamFailure.AUTH_ERROR;
                case "22" -> UpstreamFailure.RATE_LIMITED;
                default -> UpstreamFailure.ERROR;
            };
            String msg = "건축HUB 오류(resultCode " + resultCode + (resultMsg == null ? "" : " " + resultMsg) + ")";
            return new PageResult(f, resultCode, msg, null, List.of(), raw);
        }
        JsonNode bodyNode = response.path("body");
        Integer total = JsonBodies.intValue(bodyNode.get("totalCount"));
        // 1·2. items: "" / {"item": []} / {"item": {...}} / {"item": [...]}
        JsonNode itemsNode = bodyNode.get("items");
        List<JsonNode> items = (itemsNode == null || !itemsNode.isObject())
                ? List.of()
                : JsonBodies.asList(itemsNode.get("item"));
        return new PageResult(null, resultCode, null, total == null ? items.size() : total, items, raw);
    }
}
