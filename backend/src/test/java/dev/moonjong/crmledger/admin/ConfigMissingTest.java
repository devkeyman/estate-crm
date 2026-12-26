package dev.moonjong.crmledger.admin;

import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.status.ApiStatusService;
import dev.moonjong.crmledger.status.dto.ApiStatusReport;
import dev.moonjong.crmledger.support.IntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MvcResult;

/** E4·E14: 키와 ADMIN_TOKEN이 모두 비어 있어도 앱은 뜨고, 조회는 CONFIG_ERROR(503), 쓰기 API는 403. */
@TestPropertySource(properties = {
        "app.juso.confm-key=", "app.building-hub.service-key=", "app.vworld.api-key=", "app.admin-token="})
class ConfigMissingTest extends IntegrationTestBase {

    @Autowired
    ApiStatusService apiStatusService;

    @Test
    void 헬스체크는_200이고_키_설정여부가_false() throws Exception {
        JsonNode h = json(mvc.perform(get("/api/health")).andReturn());
        assertThat(h.path("status").asText()).isEqualTo("ok");
        assertThat(h.at("/config/data_go_kr_api_key").asBoolean()).isFalse();
        assertThat(h.at("/config/juso_confm_key").asBoolean()).isFalse();
        assertThat(h.at("/config/vworld_api_key").asBoolean()).isFalse();
    }

    @Test
    void E4_키가_없으면_CONFIG_ERROR_503이고_외부를_부르지_않는다() throws Exception {
        MvcResult byAddress = mvc.perform(get("/api/lookup").param("q", "서울특별시 마포구 성암로 301")).andReturn();
        assertThat(byAddress.getResponse().getStatus()).isEqualTo(503);
        assertThat(json(byAddress).at("/status/code").asText()).isEqualTo("CONFIG_ERROR");

        MvcResult byPnu = mvc.perform(get("/api/lookup").param("pnu", "1126010200100830008")).andReturn();
        assertThat(byPnu.getResponse().getStatus()).isEqualTo(503);
        JsonNode body = json(byPnu);
        assertThat(body.at("/status/code").asText()).isEqualTo("CONFIG_ERROR");
        assertThat(body.at("/building/status").asText()).isEqualTo("NOT_CONFIGURED");
        assertThat(body.at("/land_use/status").asText()).isEqualTo("NOT_CONFIGURED");
        WIREMOCK.verify(0, anyRequestedFor(anyUrl()));
    }

    @Test
    void E14_ADMIN_TOKEN이_비어_있으면_쓰기_API는_403() throws Exception {
        MvcResult r = mvc.perform(post("/api/admin/batches").header("X-Admin-Token", "")
                .contentType(MediaType.APPLICATION_JSON).content("{\"job_type\":\"PROPERTY_REVERIFY\"}")).andReturn();
        assertThat(r.getResponse().getStatus()).isEqualTo(403);
        assertThat(json(r).at("/status/code").asText()).isEqualTo("FORBIDDEN");
        assertThat(mvc.perform(post("/api/admin/api-status/probe").header("X-Admin-Token", "anything"))
                .andReturn().getResponse().getStatus()).isEqualTo(403);
    }

    @Test
    void 점검은_키가_없으면_외부를_부르지_않고_CONFIG_MISSING() {
        ApiStatusReport report = apiStatusService.probe(24);
        assertThat(report.latest()).extracting(v -> v.status().name())
                .containsExactly("CONFIG_MISSING", "CONFIG_MISSING", "CONFIG_MISSING");
        WIREMOCK.verify(0, anyRequestedFor(anyUrl()));
    }
}
