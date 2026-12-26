package dev.moonjong.crmledger.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * 애플리케이션 설정. 외부 API 키는 환경변수로만 받는다.
 * 키가 비어 있어도 기동은 되어야 하므로(CONFIG_ERROR로 응답) 키 필드에는 @NotBlank를 걸지 않는다.
 */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @DefaultValue("0.2.0") String version,
        @DefaultValue("Asia/Seoul") String zone,
        @DefaultValue("") String adminToken,
        @Valid @NotNull @DefaultValue Http http,
        @Valid @NotNull @DefaultValue Cache cache,
        @Valid @NotNull @DefaultValue Retry retry,
        @Valid @NotNull @DefaultValue Juso juso,
        @Valid @NotNull @DefaultValue BuildingHub buildingHub,
        @Valid @NotNull @DefaultValue Vworld vworld,
        @Valid @NotNull @DefaultValue Status status,
        @Valid @NotNull @DefaultValue Batch batch) {

    public record Http(
            @DefaultValue("3s") @NotNull Duration connectTimeout,
            @DefaultValue("15s") @NotNull Duration readTimeout,
            @DefaultValue("2097152") int maxBodyBytes) {
    }

    public record Cache(
            @DefaultValue("600s") @NotNull Duration ttl,
            @DefaultValue("1000") long maxSize) {
    }

    /** transport 오류·5xx·429만 재시도한다. backoffs 개수 = 최대 재시도 횟수. */
    public record Retry(@DefaultValue({"500ms", "1500ms"}) List<Duration> backoffs) {
    }

    public record Juso(
            @DefaultValue("https://business.juso.go.kr") @NotBlank String baseUrl,
            @DefaultValue("") String confmKey) {
        public boolean configured() {
            return confmKey != null && !confmKey.isBlank();
        }
    }

    public record BuildingHub(
            @DefaultValue("https://apis.data.go.kr/1613000/BldRgstHubService") @NotBlank String baseUrl,
            @DefaultValue("") String serviceKey) {
        public boolean configured() {
            return serviceKey != null && !serviceKey.isBlank();
        }
    }

    public record Vworld(
            @DefaultValue("https://api.vworld.kr") @NotBlank String baseUrl,
            @DefaultValue("") String apiKey,
            @DefaultValue("localhost") String domain) {
        public boolean configured() {
            return apiKey != null && !apiKey.isBlank();
        }
    }

    public record Status(
            @DefaultValue("30m") @NotNull Duration probeInterval,
            @DefaultValue("서울특별시 마포구 성암로 301") String probeAddress,
            @DefaultValue("1126010200100830008") String probePnu) {
    }

    public record Batch(@DefaultValue("0 0 7 * * *") String cron) {
    }

    public boolean adminTokenConfigured() {
        return adminToken != null && !adminToken.isBlank();
    }
}
