package dev.moonjong.crmledger.health;

import dev.moonjong.crmledger.common.Times;
import dev.moonjong.crmledger.config.AppProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.sql.Connection;
import java.time.Clock;
import java.time.OffsetDateTime;
import javax.sql.DataSource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** /api/health(계획서 5.3, 7.3). 키 값이 아니라 설정 여부(bool)만 돌려준다. */
@Tag(name = "health")
@RestController
public class HealthController {

    private final AppProperties props;
    private final DataSource dataSource;
    private final Clock clock;

    public HealthController(AppProperties props, DataSource dataSource, Clock clock) {
        this.props = props;
        this.dataSource = dataSource;
        this.clock = clock;
    }

    public record HealthResponse(String status, String version, OffsetDateTime time, String db, ConfigFlags config) {
    }

    public record ConfigFlags(boolean dataGoKrApiKey, boolean jusoConfmKey, boolean vworldApiKey, String vworldDomain) {
    }

    @Operation(summary = "상태·키 설정 여부·DB")
    @GetMapping("/api/health")
    public HealthResponse health() {
        String db;
        try (Connection c = dataSource.getConnection()) {
            db = c.isValid(1) ? "up" : "down";
        } catch (Exception e) {
            db = "down";
        }
        return new HealthResponse("ok", props.version(), Times.now(clock), db,
                new ConfigFlags(props.buildingHub().configured(), props.juso().configured(),
                        props.vworld().configured(), props.vworld().domain()));
    }
}
