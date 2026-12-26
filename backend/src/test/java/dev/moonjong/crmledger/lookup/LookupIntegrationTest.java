package dev.moonjong.crmledger.lookup;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static dev.moonjong.crmledger.support.Stubs.JUSO;
import static dev.moonjong.crmledger.support.Stubs.LAND;
import static dev.moonjong.crmledger.support.Stubs.RECAP;
import static dev.moonjong.crmledger.support.Stubs.TITLE;
import static dev.moonjong.crmledger.support.Stubs.fixture;
import static dev.moonjong.crmledger.support.Stubs.stub;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.support.Fixtures;
import dev.moonjong.crmledger.support.IntegrationTestBase;
import dev.moonjong.crmledger.support.Stubs;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** /api/lookup·단독 조회 통합 테스트(WireMock + Testcontainers PostgreSQL). */
class LookupIntegrationTest extends IntegrationTestBase {

    private JsonNode lookup(String query, int expectedStatus) throws Exception {
        // URI 객체로 넘겨 MockMvc가 이미 인코딩된 값을 다시 인코딩하지 않게 한다.
        MvcResult r = mvc.perform(get(java.net.URI.create("/api/lookup" + query))).andReturn();
        assertThat(r.getResponse().getStatus()).as(r.getResponse().getContentAsString()).isEqualTo(expectedStatus);
        return json(r);
    }

    @Test
    void N1_주소_1건이면_자동확정하고_대장과_토지이용계획을_함께_돌려준다() throws Exception {
        Stubs.seongamHappyPath(WIREMOCK);
        MvcResult r = mvc.perform(get("/api/lookup").param("q", "서울특별시 마포구 성암로 301")).andReturn();
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        String requestId = r.getResponse().getHeader("X-Request-Id");
        JsonNode body = json(r);

        assertThat(requestId).matches("[0-9a-f]{8}");
        assertThat(body.path("request_id").asText()).isEqualTo(requestId);
        assertThat(body.path("checked_at").asText()).endsWith("+09:00");
        assertThat(body.at("/status/code").asText()).isEqualTo("OK");
        assertThat(body.at("/status/message").asText()).isEqualTo("건축물대장과 토지이용계획을 모두 조회했습니다.");
        assertThat(body.at("/query/q").asText()).isEqualTo("서울특별시 마포구 성암로 301");
        assertThat(body.at("/query/pnu").isNull()).isTrue();
        JsonNode resolved = body.path("resolved");
        assertThat(resolved.path("pnu").asText()).isEqualTo("1144012700115950000");
        assertThat(resolved.path("jibun_address").asText()).isEqualTo("서울특별시 마포구 상암동 1595");
        assertThat(resolved.path("plat_gb_label").asText()).isEqualTo("대지");
        assertThat(resolved.path("is_apartment_complex").asText()).isEqualTo("0");
        assertThat(resolved.path("source").asText()).isEqualTo("행정안전부 도로명주소 검색 API");
        assertThat(body.path("candidates")).isEmpty();

        JsonNode building = body.path("building");
        assertThat(building.path("status").asText()).isEqualTo("OK");
        assertThat(building.path("summary_basis").asText()).isEqualTo("표제부");
        assertThat(building.at("/summary/use_apr_day").asText()).isEqualTo("2012-08-30");
        assertThat(building.has("raw")).isFalse();                 // lookup 안에서는 생략
        assertThat(building.path("excluded_count").asInt()).isZero();
        JsonNode landUse = body.path("land_use");
        assertThat(landUse.path("status").asText()).isEqualTo("OK");
        assertThat(landUse.path("representative").get(0).asText()).isEqualTo("일반상업지역");
        assertThat(landUse.has("raw")).isFalse();

        assertThat(body.at("/official_documents/registry/status").asText()).isEqualTo("NOT_INTEGRATED");
        assertThat(body.at("/official_documents/cadastral_map/connected").asBoolean()).isFalse();
        JsonNode raw = body.path("raw");
        assertThat(raw.has("juso") && raw.has("getBrRecapTitleInfo") && raw.has("getBrTitleInfo")
                && raw.has("getLandUseAttr")).isTrue();
        assertThat(raw.at("/juso/results/common/totalCount").asText()).isEqualTo("1");   // 원문 키 그대로(camelCase)
        assertThat(body.has("elapsed_ms")).isTrue();

        // 저장: 이력 1건 + 스냅샷 + 호출 로그 4건(주소, 총괄, 표제, 토지)
        assertThat(jdbc.queryForObject("select status_code from lookup_history where request_id = ?", String.class,
                requestId)).isEqualTo("OK");
        assertThat(jdbc.queryForObject("select count(*) from api_call_log where request_id = ?", Integer.class,
                requestId)).isEqualTo(4);
        assertThat(jdbc.queryForObject("select count(*) from land_use_item i join land_use_snapshot s "
                + "on s.id = i.land_use_snapshot_id join lookup_history h on h.id = s.lookup_history_id "
                + "where h.request_id = ?", Integer.class, requestId)).isEqualTo(9);
        // 서비스키는 쿼리 값으로 엄격 인코딩되어 '+', '/', '='가 그대로 전달된다
        WIREMOCK.verify(getRequestedFor(urlPathEqualTo(TITLE)).withQueryParam("serviceKey", equalTo("test+key/==")));
        WIREMOCK.verify(getRequestedFor(urlPathEqualTo(LAND)).withQueryParam("domain", equalTo("localhost")));
    }

    @Test
    void E2_후보가_2건_이상이면_NEED_SELECTION과_후보목록() throws Exception {
        stub(WIREMOCK, JUSO, fixture("juso_multiple.json"));
        JsonNode body = lookup("?q=%ED%85%8C%ED%97%A4%EB%9E%80%EB%A1%9C", 200);
        assertThat(body.at("/status/code").asText()).isEqualTo("NEED_SELECTION");
        assertThat(body.path("candidates")).hasSize(2);
        assertThat(body.path("candidates").get(0).has("raw")).isTrue();
        assertThat(body.path("resolved").isNull()).isTrue();
        WIREMOCK.verify(0, getRequestedFor(urlPathEqualTo(TITLE)));
    }

    @Test
    void 후보를_골라_PNU로_조회하면_넘긴_주소_문자열로_resolved를_채운다() throws Exception {
        stub(WIREMOCK, RECAP, fixture("bldr_recap_empty_string.json"));
        stub(WIREMOCK, TITLE, fixture("bldr_title_empty_array.json"));
        stub(WIREMOCK, LAND, fixture("landuse_sangbong_10.json"));
        JsonNode body = lookup("?pnu=1126010200100830008&jibun=%EC%83%81%EB%B4%89%EB%8F%99%2083-8&building_name=X", 200);
        // E7 유형: 대장 0건 + 토지이용계획 OK → PARTIAL
        assertThat(body.at("/status/code").asText()).isEqualTo("PARTIAL");
        assertThat(body.at("/building/status").asText()).isEqualTo("NOT_FOUND");
        assertThat(body.at("/building/message").asText()).isEqualTo("등록된 건축물대장이 없습니다.");
        assertThat(body.at("/resolved/jibun_address").asText()).isEqualTo("상봉동 83-8");
        assertThat(body.at("/resolved/building_name").asText()).isEqualTo("X");
        assertThat(body.at("/query/pnu").asText()).isEqualTo("1126010200100830008");
        assertThat(body.at("/raw/juso").isNull()).isTrue();
    }

    @Test
    void PNU만_넘기면_법정동명은_토지이용계획_ldCodeNm으로_채운다() throws Exception {
        stub(WIREMOCK, RECAP, fixture("bldr_recap_empty_string.json"));
        stub(WIREMOCK, TITLE, fixture("bldr_title_empty_array.json"));
        stub(WIREMOCK, LAND, fixture("landuse_sangbong_10.json"));
        JsonNode body = lookup("?pnu=1126010200100830008", 200);
        assertThat(body.at("/resolved/jibun_address").asText()).isEqualTo("서울특별시 중랑구 상봉동 83-8");
        assertThat(body.at("/resolved/source").asText()).isEqualTo("PNU 직접 입력");
    }

    @Test
    void E1_주소_0건이면_NOT_FOUND_404() throws Exception {
        stub(WIREMOCK, JUSO, fixture("juso_notfound.json"));
        JsonNode body = lookup("?q=%EC%97%86%EB%8A%94%EC%A3%BC%EC%86%8C", 404);
        assertThat(body.at("/status/code").asText()).isEqualTo("NOT_FOUND");
        assertThat(body.at("/status/message").asText()).isEqualTo("주소를 찾지 못했습니다.");
        assertThat(body.at("/raw/juso/results/common/totalCount").asText()).isEqualTo("0");
    }

    @Test
    void E5_주소API_인증오류는_AUTH_ERROR_502() throws Exception {
        stub(WIREMOCK, JUSO, fixture("juso_error_E0001.json"));
        JsonNode body = lookup("?q=%EC%84%9C%EC%9A%B8", 502);
        assertThat(body.at("/status/code").asText()).isEqualTo("AUTH_ERROR");
        assertThat(body.toString()).doesNotContain("test-juso-key");
    }

    @Test
    void E9_E11_입력오류는_INVALID_INPUT_400() throws Exception {
        for (String q : new String[]{"?q=", "?q=%20%20", "", "?pnu=123", "?pnu=112601020010083000a",
                "?q=a", "?propertyId=abc&q=%EC%84%9C%EC%9A%B8"}) {
            JsonNode body = lookup(q, 400);
            assertThat(body.at("/status/code").asText()).as(q).isEqualTo("INVALID_INPUT");
            assertThat(body.path("request_id").asText()).matches("[0-9a-f]{8}");
            assertThat(body.has("checked_at")).isTrue();
        }
        WIREMOCK.verify(0, getRequestedFor(urlPathEqualTo(JUSO)));
    }

    @Test
    void E6_대장_500이어도_토지이용계획은_표시되고_PARTIAL_재시도는_최대_2회() throws Exception {
        stub(WIREMOCK, JUSO, fixture("juso_seongam301.json"));
        stub(WIREMOCK, RECAP, aResponse().withStatus(500));
        stub(WIREMOCK, TITLE, aResponse().withStatus(500));
        stub(WIREMOCK, LAND, Stubs.json(Fixtures.landUseFor("1144012700115950000")));
        JsonNode body = lookup("?q=%EC%84%B1%EC%95%94%EB%A1%9C301", 200);
        assertThat(body.at("/status/code").asText()).isEqualTo("PARTIAL");
        assertThat(body.at("/building/status").asText()).isEqualTo("ERROR");
        assertThat(body.at("/land_use/status").asText()).isEqualTo("OK");
        assertThat(body.at("/land_use/items")).hasSize(9);
        WIREMOCK.verify(3, getRequestedFor(urlPathEqualTo(RECAP)));   // 최초 1 + 재시도 2
    }

    @Test
    void E6_토지이용계획_타임아웃이어도_대장은_표시되고_PARTIAL() throws Exception {
        stub(WIREMOCK, JUSO, fixture("juso_seongam301.json"));
        stub(WIREMOCK, RECAP, fixture("bldr_recap_empty_string.json"));
        stub(WIREMOCK, TITLE, fixture("bldr_title_single_object.json"));
        stub(WIREMOCK, LAND, Stubs.json(Fixtures.landUseFor("1144012700115950000")).withFixedDelay(1500));
        JsonNode body = lookup("?q=%EC%84%B1%EC%95%94%EB%A1%9C301", 200);
        assertThat(body.at("/status/code").asText()).isEqualTo("PARTIAL");
        assertThat(body.at("/land_use/status").asText()).isEqualTo("TIMEOUT");
        assertThat(body.at("/building/status").asText()).isEqualTo("OK");
        String requestId = body.path("request_id").asText();
        assertThat(jdbc.queryForObject("select error_code from api_call_log where request_id = ? and service = 'VWORLD'",
                String.class, requestId)).isEqualTo("UPSTREAM_TIMEOUT");
    }

    @Test
    void 대장_인증오류_봉투와_토지이용계획_정상이면_PARTIAL() throws Exception {
        stub(WIREMOCK, JUSO, fixture("juso_seongam301.json"));
        stub(WIREMOCK, RECAP, fixture("bldr_error_30.json").withStatus(401));
        stub(WIREMOCK, TITLE, fixture("bldr_error_30.json").withStatus(401));
        stub(WIREMOCK, LAND, Stubs.json(Fixtures.landUseFor("1144012700115950000")));
        JsonNode body = lookup("?q=%EC%84%B1%EC%95%94%EB%A1%9C301", 200);
        assertThat(body.at("/building/status").asText()).isEqualTo("AUTH_ERROR");
        assertThat(body.at("/raw/getBrTitleInfo/OpenAPI_ServiceResponse/cmmMsgHeader/returnReasonCode").asText())
                .isEqualTo("30");
        WIREMOCK.verify(1, getRequestedFor(urlPathEqualTo(RECAP)));   // 인증 4xx는 재시도하지 않는다
    }

    @Test
    void E8_응답_bun_ji가_요청과_다르면_TARGET_MISMATCH_409_원문은_확인가능() throws Exception {
        stub(WIREMOCK, JUSO, fixture("juso_seongam301.json"));
        stub(WIREMOCK, RECAP, fixture("bldr_recap_empty_string.json"));
        stub(WIREMOCK, TITLE, fixture("bldr_title_mismatch.json"));
        stub(WIREMOCK, LAND, Stubs.json(Fixtures.landUseFor("1144012700115950000")));
        JsonNode body = lookup("?q=%EC%84%B1%EC%95%94%EB%A1%9C301", 409);
        assertThat(body.at("/status/code").asText()).isEqualTo("TARGET_MISMATCH");
        assertThat(body.at("/building/status").asText()).isEqualTo("MISMATCH");
        assertThat(body.at("/building/summary").isNull()).isTrue();
        assertThat(body.at("/raw/getBrTitleInfo/response/body/items/item/bun").asText()).isEqualTo("1596");
    }

    @Test
    void 일부만_불일치면_일치항목만_쓰고_excluded_count를_남긴다() throws Exception {
        stub(WIREMOCK, JUSO, fixture("juso_seongam301.json"));
        stub(WIREMOCK, RECAP, fixture("bldr_recap_single.json"));
        stub(WIREMOCK, TITLE, fixture("bldr_title_multi.json"));
        stub(WIREMOCK, LAND, Stubs.json(Fixtures.landUseFor("1144012700115950000")));
        JsonNode body = lookup("?q=%EC%84%B1%EC%95%94%EB%A1%9C301", 200);
        assertThat(body.at("/status/code").asText()).isEqualTo("OK");
        assertThat(body.at("/building/excluded_count").asInt()).isEqualTo(1);
        assertThat(body.at("/building/titles")).hasSize(2);
        assertThat(body.at("/building/summary_basis").asText()).isEqualTo("총괄표제부");
        assertThat(body.at("/building/warnings/0").asText()).isEqualTo("일부 응답이 요청 필지와 달라 제외했습니다 1건");
    }

    @Test
    void 같은_조회는_캐시에서_답하고_외부를_다시_부르지_않는다() throws Exception {
        Stubs.seongamHappyPath(WIREMOCK);
        lookup("?q=%EC%84%B1%EC%95%94%EB%A1%9C301", 200);
        JsonNode second = lookup("?q=%EC%84%B1%EC%95%94%EB%A1%9C301", 200);
        WIREMOCK.verify(1, getRequestedFor(urlPathEqualTo(JUSO)));
        WIREMOCK.verify(1, getRequestedFor(urlPathEqualTo(TITLE)));
        WIREMOCK.verify(1, getRequestedFor(urlPathEqualTo(LAND)));
        assertThat(jdbc.queryForObject("select count(*) from api_call_log where request_id = ? and result_code = 'CACHE'",
                Integer.class, second.path("request_id").asText())).isEqualTo(4);
    }

    @Test
    void 단독조회_building_land_use_address_search() throws Exception {
        stub(WIREMOCK, RECAP, fixture("bldr_recap_empty_string.json"));
        stub(WIREMOCK, TITLE, fixture("bldr_title_single_object.json"));
        MvcResult b = mvc.perform(get("/api/building").param("sigunguCd", "11440").param("bjdongCd", "12700")
                .param("platGbCd", "0").param("bun", "1595").param("ji", "0")).andReturn();
        assertThat(b.getResponse().getStatus()).isEqualTo(200);
        JsonNode bj = json(b);
        assertThat(bj.at("/query/pnu").asText()).isEqualTo("1144012700115950000");
        assertThat(bj.at("/query/ji").asText()).isEqualTo("0000");
        assertThat(bj.at("/building/raw/getBrTitleInfo").isObject()).isTrue();   // 단독 조회에는 raw 포함

        stub(WIREMOCK, LAND, fixture("landuse_empty.json"));
        MvcResult l = mvc.perform(get("/api/land-use").param("pnu", "1126010200100830008")).andReturn();
        assertThat(l.getResponse().getStatus()).isEqualTo(404);
        assertThat(json(l).at("/land_use/status").asText()).isEqualTo("NOT_FOUND");

        stub(WIREMOCK, LAND, fixture("landuse_incorrect_key.json"));
        MvcResult l2 = mvc.perform(get("/api/land-use").param("pnu", "1126010200100830007")).andReturn();
        assertThat(l2.getResponse().getStatus()).isEqualTo(502);
        assertThat(json(l2).at("/status/code").asText()).isEqualTo("AUTH_ERROR");

        stub(WIREMOCK, JUSO, fixture("juso_multiple.json"));
        MvcResult a = mvc.perform(get("/api/address/search").param("q", "테헤란로").param("source", "ADMIN")).andReturn();
        assertThat(a.getResponse().getStatus()).isEqualTo(200);
        JsonNode aj = json(a);
        assertThat(aj.at("/status/code").asText()).isEqualTo("OK");
        assertThat(aj.path("candidates")).hasSize(2);
        assertThat(aj.at("/raw/juso").isObject()).isTrue();
        assertThat(jdbc.queryForObject("select source from lookup_history where request_id = ?", String.class,
                aj.path("request_id").asText())).isEqualTo("ADMIN");

        MvcResult bad = mvc.perform(get("/api/building").param("sigunguCd", "1")).andReturn();
        assertThat(bad.getResponse().getStatus()).isEqualTo(400);
    }
}
