package dev.moonjong.crmledger.status;

import dev.moonjong.crmledger.address.JusoClient;
import dev.moonjong.crmledger.address.ParcelKey;
import dev.moonjong.crmledger.building.BuildingHubClient;
import dev.moonjong.crmledger.common.RequestIds;
import dev.moonjong.crmledger.common.Strings;
import dev.moonjong.crmledger.common.Times;
import dev.moonjong.crmledger.common.upstream.ApiCallRecord;
import dev.moonjong.crmledger.common.upstream.UpstreamFailure;
import dev.moonjong.crmledger.common.upstream.UpstreamResult;
import dev.moonjong.crmledger.config.AppProperties;
import dev.moonjong.crmledger.history.ApiCallLog;
import dev.moonjong.crmledger.history.ApiCallLogRepository;
import dev.moonjong.crmledger.landuse.VWorldClient;
import dev.moonjong.crmledger.status.dto.ApiStatusReport;
import dev.moonjong.crmledger.status.dto.ApiStatusView;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * API 상태 점검(계획서 6.7, 7.9): 서비스 3종에 표본 호출 1건씩 → UP / CONFIG_MISSING / DEGRADED / DOWN.
 * 키가 비어 있으면 외부 호출을 하지 않고 CONFIG_MISSING으로 기록한다. 캐시는 거치지 않는다(실제 상태 확인).
 */
@Service
public class ApiStatusService {

    public static final List<String> SERVICES = List.of(JusoClient.SERVICE, BuildingHubClient.SERVICE, VWorldClient.SERVICE);
    private static final Logger log = LoggerFactory.getLogger(ApiStatusService.class);

    private final JusoClient jusoClient;
    private final BuildingHubClient buildingClient;
    private final VWorldClient vworldClient;
    private final ApiStatusSnapshotRepository snapshotRepository;
    private final ApiCallLogRepository apiCallLogRepository;
    private final AppProperties props;
    private final ExecutorService executor;
    private final TransactionTemplate tx;
    private final Clock clock;

    public ApiStatusService(JusoClient jusoClient, BuildingHubClient buildingClient, VWorldClient vworldClient,
                            ApiStatusSnapshotRepository snapshotRepository, ApiCallLogRepository apiCallLogRepository,
                            AppProperties props, @Qualifier("virtualExecutor") ExecutorService executor,
                            TransactionTemplate tx, Clock clock) {
        this.jusoClient = jusoClient;
        this.buildingClient = buildingClient;
        this.vworldClient = vworldClient;
        this.snapshotRepository = snapshotRepository;
        this.apiCallLogRepository = apiCallLogRepository;
        this.props = props;
        this.executor = executor;
        this.tx = tx;
        this.clock = clock;
    }

    /** 외부 호출 중에는 트랜잭션을 잡지 않고, 결과 저장만 짧은 트랜잭션으로 한다. */
    public ApiStatusReport probe(int hours) {
        String requestId = RequestIds.current();
        ParcelKey probeParcel = ParcelKey.fromPnu(props.status().probePnu());
        CompletableFuture<Probe> juso = run(JusoClient.SERVICE, jusoClient.configured(),
                () -> jusoClient.search(props.status().probeAddress(), 1));
        CompletableFuture<Probe> building = run(BuildingHubClient.SERVICE, buildingClient.configured(),
                () -> buildingClient.fetch(BuildingHubClient.OP_TITLE, probeParcel, 1));
        CompletableFuture<Probe> vworld = run(VWorldClient.SERVICE, vworldClient.configured(),
                () -> vworldClient.fetch(props.status().probePnu(), 1));
        List<Probe> probes = List.of(juso.join(), building.join(), vworld.join());
        tx.executeWithoutResult(s -> {
            for (Probe p : probes) {
                snapshotRepository.save(p.snapshot);
                for (ApiCallRecord c : p.calls) {
                    ApiCallLog l = ApiCallLog.create();
                    l.setRequestId(requestId);
                    l.setService(c.service());
                    l.setOperation(c.operation());
                    l.setHttpStatus(c.httpStatus());
                    l.setResultCode(Strings.cut(c.resultCode(), 20));
                    l.setItemCount(c.itemCount());
                    l.setElapsedMs(c.elapsedMs());
                    l.setErrorCode(c.errorCode());
                    l.setCalledAt(c.calledAt());
                    apiCallLogRepository.save(l);
                }
            }
        });
        probes.forEach(p -> log.info("api_status service={} status={} ms={}", p.snapshot.getService(),
                p.snapshot.getStatus(), p.snapshot.getLatencyMs()));
        return report(hours);
    }

    private record Probe(ApiStatusSnapshot snapshot, List<ApiCallRecord> calls) {
    }

    private <T> CompletableFuture<Probe> run(String service, boolean configured, Supplier<UpstreamResult<T>> call) {
        Instant now = Instant.now(clock);
        if (!configured) {
            return CompletableFuture.completedFuture(new Probe(
                    snapshot(service, ApiHealth.CONFIG_MISSING, null, null, "API 키가 설정되지 않아 점검하지 않았습니다.", now),
                    List.of()));
        }
        return CompletableFuture.supplyAsync(() -> {
            long started = System.nanoTime();
            UpstreamResult<T> r = call.get();
            int ms = (int) ((System.nanoTime() - started) / 1_000_000);
            ApiHealth health = r.success() ? ApiHealth.UP : map(r.failure());
            String msg = r.success() ? "정상 응답" : r.message();
            return new Probe(snapshot(service, health, ms, r.resultCode(), msg, now), r.calls());
        }, executor).exceptionally(ex -> {
            log.error("api_status_probe_error service={}", service, ex);
            return new Probe(snapshot(service, ApiHealth.DOWN, null, null, "점검 중 내부 오류", now), List.of());
        });
    }

    static ApiHealth map(UpstreamFailure f) {
        return switch (f) {
            case NOT_CONFIGURED, AUTH_ERROR -> ApiHealth.CONFIG_MISSING;
            case RATE_LIMITED -> ApiHealth.DEGRADED;
            default -> ApiHealth.DOWN;
        };
    }

    private static ApiStatusSnapshot snapshot(String service, ApiHealth status, Integer ms, String code, String msg,
                                              Instant at) {
        ApiStatusSnapshot s = ApiStatusSnapshot.create();
        s.setService(service);
        s.setStatus(status);
        s.setLatencyMs(ms);
        s.setResultCode(Strings.cut(code, 20));
        s.setMessage(Strings.cut(msg, 300));
        s.setCheckedAt(at);
        return s;
    }

    @Transactional(readOnly = true)
    public ApiStatusReport report(int hours) {
        Instant from = Instant.now(clock).minus(Duration.ofHours(hours));
        List<ApiStatusView> history = snapshotRepository.findByCheckedAtGreaterThanEqualOrderByCheckedAtDescIdDesc(from)
                .stream().map(ApiStatusService::view).toList();
        Map<String, Long> errors = new LinkedHashMap<>();
        SERVICES.forEach(s -> errors.put(s, 0L));
        for (Object[] row : apiCallLogRepository.countErrorsSince(from)) {
            errors.put((String) row[0], (Long) row[1]);
        }
        return new ApiStatusReport(latest(), history, errors);
    }

    @Transactional(readOnly = true)
    public List<ApiStatusView> latest() {
        return SERVICES.stream().map(s -> snapshotRepository.findTopByServiceOrderByCheckedAtDescIdDesc(s)
                        .map(ApiStatusService::view)
                        .orElse(new ApiStatusView(s, ApiHealth.UNKNOWN, null, null, null, null)))
                .toList();
    }

    static ApiStatusView view(ApiStatusSnapshot s) {
        return new ApiStatusView(s.getService(), s.getStatus(), s.getLatencyMs(), s.getResultCode(), s.getMessage(),
                Times.kst(s.getCheckedAt()));
    }
}
