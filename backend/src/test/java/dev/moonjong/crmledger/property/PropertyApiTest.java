package dev.moonjong.crmledger.property;

import static dev.moonjong.crmledger.support.Stubs.LAND;
import static dev.moonjong.crmledger.support.Stubs.RECAP;
import static dev.moonjong.crmledger.support.Stubs.TITLE;
import static dev.moonjong.crmledger.support.Stubs.fixture;
import static dev.moonjong.crmledger.support.Stubs.stub;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.support.IntegrationTestBase;
import dev.moonjong.crmledger.support.Stubs;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

class PropertyApiTest extends IntegrationTestBase {

    private MvcResult send(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder b, String body)
            throws Exception {
        return mvc.perform(b.contentType(MediaType.APPLICATION_JSON).content(body.getBytes(StandardCharsets.UTF_8)))
                .andReturn();
    }

    @Test
    void 매물_CRUD() throws Exception {
        MvcResult created = send(post("/api/properties"),
                "{\"name\":\"  상암 사옥 \",\"address\":\"서울특별시 마포구 성암로 301\",\"dong_ho\":\"\",\"memo\":\"데모\"}");
        assertThat(created.getResponse().getStatus()).isEqualTo(201);
        JsonNode c = json(created);
        assertThat(c.at("/status/code").asText()).isEqualTo("OK");
        long id = c.at("/data/id").asLong();
        assertThat(c.at("/data/name").asText()).isEqualTo("상암 사옥");
        assertThat(c.at("/data/dong_ho").isNull()).isTrue();
        assertThat(c.at("/data/last_lookup").isNull()).isTrue();
        assertThat(c.at("/data/created_at").asText()).endsWith("+09:00");

        MvcResult updated = send(put("/api/properties/" + id),
                "{\"name\":\"상암 사옥 2\",\"address\":\"서울특별시 마포구 성암로 301\",\"dong_ho\":\"101동 101호\",\"memo\":null}");
        assertThat(updated.getResponse().getStatus()).isEqualTo(200);
        assertThat(json(updated).at("/data/dong_ho").asText()).isEqualTo("101동 101호");

        MvcResult list = mvc.perform(get("/api/properties").param("keyword", "사옥 2")).andReturn();
        JsonNode lj = json(list);
        assertThat(lj.at("/data/items")).anySatisfy(n -> assertThat(n.path("id").asLong()).isEqualTo(id));
        assertThat(lj.at("/data/page").asInt()).isZero();
        assertThat(lj.at("/data/size").asInt()).isEqualTo(20);
        assertThat(lj.at("/data").has("total_elements")).isTrue();
        assertThat(lj.at("/data").has("total_pages")).isTrue();

        MvcResult detail = mvc.perform(get("/api/properties/" + id)).andReturn();
        assertThat(json(detail).at("/data/property/id").asLong()).isEqualTo(id);
        assertThat(json(detail).at("/data/recent_lookups")).isEmpty();

        assertThat(mvc.perform(delete("/api/properties/" + id)).andReturn().getResponse().getStatus()).isEqualTo(204);
        MvcResult gone = mvc.perform(get("/api/properties/" + id)).andReturn();
        assertThat(gone.getResponse().getStatus()).isEqualTo(404);
        assertThat(json(gone).at("/status/code").asText()).isEqualTo("NOT_FOUND");
    }

    @Test
    void 매물_검증오류는_INVALID_INPUT() throws Exception {
        MvcResult r = send(post("/api/properties"), "{\"name\":\" \",\"address\":\"\"}");
        assertThat(r.getResponse().getStatus()).isEqualTo(400);
        assertThat(json(r).at("/status/code").asText()).isEqualTo("INVALID_INPUT");
        MvcResult broken = send(post("/api/properties"), "{not json");
        assertThat(broken.getResponse().getStatus()).isEqualTo(400);
        MvcResult tooLong = send(post("/api/properties"), "{\"name\":\"" + "가".repeat(201) + "\",\"address\":\"a\"}");
        assertThat(tooLong.getResponse().getStatus()).isEqualTo(400);
    }

    @Test
    void 매물에서_조회하면_이력에_연결되고_확정_PNU가_반영된다() throws Exception {
        MvcResult created = send(post("/api/properties"),
                "{\"name\":\"상암\",\"address\":\"서울특별시 마포구 성암로 301\"}");
        long id = json(created).at("/data/id").asLong();
        Stubs.seongamHappyPath(WIREMOCK);
        MvcResult lookup = mvc.perform(get("/api/lookup").param("q", "서울특별시 마포구 성암로 301")
                .param("propertyId", String.valueOf(id))).andReturn();
        assertThat(lookup.getResponse().getStatus()).isEqualTo(200);

        JsonNode detail = json(mvc.perform(get("/api/properties/" + id)).andReturn());
        assertThat(detail.at("/data/property/pnu").asText()).isEqualTo("1144012700115950000");
        assertThat(detail.at("/data/property/road_address").asText()).isEqualTo("서울특별시 마포구 성암로 301 (상암동)");
        assertThat(detail.at("/data/property/last_lookup/status_code").asText()).isEqualTo("OK");
        assertThat(detail.at("/data/recent_lookups")).hasSize(1);
        assertThat(detail.at("/data/recent_lookups/0/property_id").asLong()).isEqualTo(id);

        JsonNode list = json(mvc.perform(get("/api/properties")).andReturn());
        assertThat(list.at("/data/items")).anySatisfy(n -> {
            assertThat(n.path("id").asLong()).isEqualTo(id);
            assertThat(n.at("/last_lookup/status_code").asText()).isEqualTo("OK");
        });

        // 없는 매물로 조회하면 404
        stub(WIREMOCK, RECAP, fixture("bldr_recap_empty_string.json"));
        stub(WIREMOCK, TITLE, fixture("bldr_title_empty_array.json"));
        stub(WIREMOCK, LAND, fixture("landuse_empty.json"));
        MvcResult missing = mvc.perform(get("/api/lookup").param("pnu", "1126010200100830008")
                .param("propertyId", "999999")).andReturn();
        assertThat(missing.getResponse().getStatus()).isEqualTo(404);

        // 매물 삭제 후에도 이력은 남고 property_id만 비워진다(ON DELETE SET NULL)
        mvc.perform(delete("/api/properties/" + id));
        assertThat(jdbc.queryForObject("select count(*) from lookup_history where request_id = ? and property_id is null",
                Integer.class, json(lookup).path("request_id").asText())).isEqualTo(1);
    }
}
