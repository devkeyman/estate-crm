package dev.moonjong.crmledger.lookup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.support.IntegrationTestBase;
import dev.moonjong.crmledger.support.Stubs;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MvcResult;

/** E12: 저장이 실패해도 조회 응답은 정상이고, 예외를 응답으로 전파하지 않는다. */
class StorageFailureTest extends IntegrationTestBase {

    @MockitoBean
    LookupPersistenceService persistence;

    @Test
    void 저장_예외는_응답을_깨지_않는다() throws Exception {
        when(persistence.save(any())).thenThrow(new DataAccessResourceFailureException("db down"));
        Stubs.seongamHappyPath(WIREMOCK);
        MvcResult r = mvc.perform(get("/api/lookup").param("q", "서울특별시 마포구 성암로 301")).andReturn();
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        JsonNode body = json(r);
        assertThat(body.at("/status/code").asText()).isEqualTo("OK");
        assertThat(body.toString()).doesNotContain("db down");
    }
}
