package dev.moonjong.crmledger.admin;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static dev.moonjong.crmledger.support.Stubs.JUSO;
import static dev.moonjong.crmledger.support.Stubs.LAND;
import static dev.moonjong.crmledger.support.Stubs.RECAP;
import static dev.moonjong.crmledger.support.Stubs.TITLE;
import static dev.moonjong.crmledger.support.Stubs.fixture;
import static dev.moonjong.crmledger.support.Stubs.stub;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.support.Fixtures;
import dev.moonjong.crmledger.support.IntegrationTestBase;
import dev.moonjong.crmledger.support.Stubs;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

class AdminApiTest extends IntegrationTestBase {

    private static final String TOKEN = "test-admin-token";

    @BeforeEach
    void clean() {
        truncateAll();
    }

    private MvcResult postJson(String url, String body, String token) throws Exception {
        var b = post(url).contentType(MediaType.APPLICATION_JSON).content(body.getBytes(StandardCharsets.UTF_8));
        if (token != null) {
            b = b.header("X-Admin-Token", token);
        }
        return mvc.perform(b).andReturn();
    }

    @Test
    void E14_토큰이_없거나_틀리면_403_FORBIDDEN_읽기는_공개() throws Exception {
        for (String token : new String[]{null, "wrong", ""}) {
            MvcResult r = postJson("/api/admin/batches", "{\"job_type\":\"PROPERTY_REVERIFY\"}", token);
            assertThat(r.getResponse().getStatus()).isEqualTo(403);
            JsonNode body = json(r);
            assertThat(body.at("/status/code").asText()).isEqualTo("FORBIDDEN");
            assertThat(body.path("request_id").asText()).matches("[0-9a-f]{8}");
            assertThat(r.getResponse().getContentAsString(StandardCharsets.UTF_8)).doesNotContain(TOKEN);
            assertThat(mvc.perform(post("/api/admin/api-status/probe").header("X-Admin-Token", token == null ? "x" : token))
                    .andReturn().getResponse().getStatus()).isEqualTo(403);
        }
        assertThat(mvc.perform(get("/api/admin/batches")).andReturn().getResponse().getStatus()).isEqualTo(200);
        assertThat(mvc.perform(get("/api/admin/api-status")).andReturn().getResponse().getStatus()).isEqualTo(200);
        WIREMOCK.verify(0, com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor(
                com.github.tomakehurst.wiremock.client.WireMock.anyUrl()));
    }

    @Test
    void E13_배치_202_후_비동기로_실행되고_항목과_이력이_저장된다() throws Exception {
        // 매물 2건: 하나는 PNU 확정(성공), 하나는 주소가 NOT_FOUND(실패)
        jdbc.update("insert into property(name, address, pnu, jibun_address) values ('상봉', '서울특별시 중랑구 상봉동 83-8', "
                + "'1126010200100830008', '서울특별시 중랑구 상봉동 83-8')");
        jdbc.update("insert into property(name, address) values ('없는주소', '서울특별시 강남구 테헤란로 9999')");
        stub(WIREMOCK, RECAP, fixture("bldr_recap_empty_string.json"));
        stub(WIREMOCK, TITLE, fixture("bldr_title_empty_array.json"));
        stub(WIREMOCK, LAND, fixture("landuse_sangbong_10.json"));
        stub(WIREMOCK, JUSO, fixture("juso_notfound.json"));

        MvcResult started = postJson("/api/admin/batches", "{\"job_type\":\"PROPERTY_REVERIFY\"}", TOKEN);
        assertThat(started.getResponse().getStatus()).isEqualTo(202);
        JsonNode job = json(started);
        assertThat(job.at("/data/status").asText()).isEqualTo("QUEUED");
        assertThat(job.at("/data/target_count").asInt()).isEqualTo(2);
        assertThat(job.at("/data/trigger_type").asText()).isEqualTo("MANUAL");
        long id = job.at("/data/id").asLong();

        await().atMost(Duration.ofSeconds(20)).pollInterval(Duration.ofMillis(200)).until(() -> {
            JsonNode d = json(mvc.perform(get("/api/admin/batches/" + id)).andReturn());
            String s = d.at("/data/status").asText();
            return !s.equals("QUEUED") && !s.equals("RUNNING");
        });
        JsonNode detail = json(mvc.perform(get("/api/admin/batches/" + id)).andReturn());
        assertThat(detail.at("/data/status").asText()).isEqualTo("PARTIAL");
        assertThat(detail.at("/data/success_count").asInt()).isEqualTo(1);
        assertThat(detail.at("/data/failure_count").asInt()).isEqualTo(1);
        assertThat(detail.at("/data/items")).hasSize(2);
        assertThat(detail.at("/data/items/0/status").asText()).isEqualTo("SUCCESS");
        assertThat(detail.at("/data/items/0/property_name").asText()).isEqualTo("상봉");
        assertThat(detail.at("/data/items/0/lookup_history_id").isNumber()).isTrue();
        assertThat(detail.at("/data/items/1/status").asText()).isEqualTo("FAILED");
        assertThat(jdbc.queryForObject("select count(*) from lookup_history where source = 'BATCH'", Integer.class))
                .isEqualTo(2);

        JsonNode list = json(mvc.perform(get("/api/admin/batches")).andReturn());
        assertThat(list.at("/data/items/0/id").asLong()).isEqualTo(id);
        assertThat(list.at("/data/items/0").has("created_at")).isTrue();
    }

    @Test
    void 배치_요청_본문이_틀리면_400() throws Exception {
        assertThat(postJson("/api/admin/batches", "{\"job_type\":\"NOPE\"}", TOKEN).getResponse().getStatus())
                .isEqualTo(400);
        assertThat(postJson("/api/admin/batches", "{}", TOKEN).getResponse().getStatus()).isEqualTo(400);
    }

    @Test
    void API_상태_즉시점검과_조회() throws Exception {
        stub(WIREMOCK, JUSO, fixture("juso_seongam301.json"));
        stub(WIREMOCK, TITLE, aResponse().withStatus(503));
        stub(WIREMOCK, LAND, fixture("landuse_incorrect_key.json"));
        MvcResult r = mvc.perform(post("/api/admin/api-status/probe").header("X-Admin-Token", TOKEN)).andReturn();
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        JsonNode data = json(r).path("data");
        assertThat(data.path("latest")).hasSize(3);
        assertThat(data.at("/latest/0/service").asText()).isEqualTo("JUSO");
        assertThat(data.at("/latest/0/status").asText()).isEqualTo("UP");
        assertThat(data.at("/latest/1/status").asText()).isEqualTo("DOWN");
        assertThat(data.at("/latest/2/status").asText()).isEqualTo("CONFIG_MISSING");
        assertThat(data.path("history")).hasSize(3);
        assertThat(data.at("/error_counts/BUILDING_HUB").asLong()).isEqualTo(1);
        assertThat(data.at("/error_counts/JUSO").asLong()).isZero();

        JsonNode got = json(mvc.perform(get("/api/admin/api-status").param("hours", "24")).andReturn());
        assertThat(got.at("/data/latest/0/status").asText()).isEqualTo("UP");
    }

    @Test
    void 점검기록이_없으면_UNKNOWN() throws Exception {
        JsonNode got = json(mvc.perform(get("/api/admin/api-status")).andReturn());
        assertThat(got.at("/data/latest")).hasSize(3).allSatisfy(n -> {
            assertThat(n.path("status").asText()).isEqualTo("UNKNOWN");
            assertThat(n.path("checked_at").isNull()).isTrue();
        });
    }

    @Test
    void 수집이력_목록_필터_상세_대시보드() throws Exception {
        Stubs.seongamHappyPath(WIREMOCK);
        JsonNode ok = json(mvc.perform(get("/api/lookup").param("q", "서울특별시 마포구 성암로 301")).andReturn());
        stub(WIREMOCK, JUSO, fixture("juso_notfound.json"));
        mvc.perform(get("/api/lookup").param("q", "서울특별시 강남구 테헤란로 9999"));

        JsonNode all = json(mvc.perform(get("/api/admin/lookups")).andReturn());
        assertThat(all.at("/data/total_elements").asLong()).isEqualTo(2);
        assertThat(all.at("/data/items/0/status_code").asText()).isEqualTo("NOT_FOUND");   // 최신순

        JsonNode filtered = json(mvc.perform(get("/api/admin/lookups").param("status", "OK")
                .param("source", "FRONT").param("q", "1144012700")).andReturn());
        assertThat(filtered.at("/data/items")).hasSize(1);
        assertThat(json(mvc.perform(get("/api/admin/lookups").param("q", ok.path("request_id").asText())).andReturn())
                .at("/data/items")).hasSize(1);
        assertThat(json(mvc.perform(get("/api/admin/lookups").param("from", "2000-01-01").param("to", "2000-01-02"))
                .andReturn()).at("/data/items")).isEmpty();
        assertThat(mvc.perform(get("/api/admin/lookups").param("status", "NOPE")).andReturn().getResponse().getStatus())
                .isEqualTo(400);
        assertThat(mvc.perform(get("/api/admin/lookups").param("from", "2026/01/01")).andReturn().getResponse()
                .getStatus()).isEqualTo(400);

        long id = filtered.at("/data/items/0/id").asLong();
        JsonNode detail = json(mvc.perform(get("/api/admin/lookups/" + id)).andReturn()).path("data");
        assertThat(detail.path("request_id").asText()).isEqualTo(ok.path("request_id").asText());
        assertThat(detail.path("storage_ok").asBoolean()).isTrue();
        assertThat(detail.at("/building/status").asText()).isEqualTo("OK");
        assertThat(detail.at("/building/summary/bld_nm").asText()).isEqualTo("한국지역정보개발원(KLID Tower)");
        assertThat(detail.at("/building/titles/0/kind").asText()).isEqualTo("TITLE");
        assertThat(detail.at("/land_use/items")).hasSize(9);
        assertThat(detail.at("/land_use/representative/0").asText()).isEqualTo("일반상업지역");
        assertThat(detail.path("api_calls")).hasSize(4);
        assertThat(detail.at("/raw/getLandUseAttr").isObject()).isTrue();
        assertThat(mvc.perform(get("/api/admin/lookups/999999")).andReturn().getResponse().getStatus()).isEqualTo(404);

        JsonNode summary = json(mvc.perform(get("/api/admin/summary")).andReturn()).path("data");
        assertThat(summary.path("today_count").asLong()).isEqualTo(2);
        assertThat(summary.at("/status_counts/OK").asLong()).isEqualTo(1);
        assertThat(summary.at("/status_counts/NOT_FOUND").asLong()).isEqualTo(1);
        assertThat(summary.path("failures_24h").asLong()).isEqualTo(1);
        assertThat(summary.path("recent")).hasSize(2);
        assertThat(summary.path("recent_failures")).hasSize(1);
        assertThat(summary.path("api_status")).hasSize(3);
        assertThat(summary.path("latest_batch").isNull()).isTrue();
    }

    @Test
    void 헬스체크는_키_값이_아니라_설정여부만() throws Exception {
        MvcResult r = mvc.perform(get("/api/health")).andReturn();
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        JsonNode h = json(r);
        assertThat(h.path("status").asText()).isEqualTo("ok");
        assertThat(h.path("version").asText()).isEqualTo("0.2.0");
        assertThat(h.path("db").asText()).isEqualTo("up");
        assertThat(h.at("/config/data_go_kr_api_key").asBoolean()).isTrue();
        assertThat(h.at("/config/vworld_domain").asText()).isEqualTo("localhost");
        assertThat(r.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .doesNotContain("test+key").doesNotContain("test-juso-key").doesNotContain("test-vworld-key");
        assertThat(mvc.perform(get("/v3/api-docs")).andReturn().getResponse().getStatus()).isEqualTo(200);
        assertThat(mvc.perform(get("/api/nothing-here")).andReturn().getResponse().getStatus()).isEqualTo(404);
        Fixtures.text("README.md");
    }
}
