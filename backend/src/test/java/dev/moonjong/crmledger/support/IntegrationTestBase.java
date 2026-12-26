package dev.moonjong.crmledger.support;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * 통합 테스트 공통: Testcontainers PostgreSQL 16(같은 방언) + WireMock(외부 API 대역).
 * 컨테이너·WireMock은 JVM당 한 번 띄워 여러 Spring 컨텍스트가 같이 쓴다. 실제 업스트림은 부르지 않는다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTestBase {

    protected static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("crmledger").withUsername("crmledger").withPassword("test");
    protected static final WireMockServer WIREMOCK = new WireMockServer(wireMockConfig().dynamicPort());

    static {
        POSTGRES.start();
        WIREMOCK.start();
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
        r.add("app.juso.base-url", () -> WIREMOCK.baseUrl() + "/juso");
        r.add("app.building-hub.base-url", () -> WIREMOCK.baseUrl() + "/1613000/BldRgstHubService");
        r.add("app.vworld.base-url", () -> WIREMOCK.baseUrl() + "/vworld");
    }

    protected static final ObjectMapper MAPPER = new ObjectMapper();

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected CacheManager cacheManager;
    @Autowired
    protected JdbcTemplate jdbc;

    @BeforeEach
    void resetDoubles() {
        WIREMOCK.resetAll();
        cacheManager.getCacheNames().forEach(n -> cacheManager.getCache(n).clear());
    }

    protected void truncateAll() {
        jdbc.execute("TRUNCATE batch_job_item, batch_job, api_status_snapshot, api_call_log, land_use_item, "
                + "land_use_snapshot, building_title, building_snapshot, lookup_candidate, lookup_history, property "
                + "RESTART IDENTITY CASCADE");
    }

    protected static JsonNode json(MvcResult r) throws Exception {
        return MAPPER.readTree(r.getResponse().getContentAsByteArray());
    }
}
