package dev.moonjong.crmledger.lookup;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.address.AddressOutcome;
import dev.moonjong.crmledger.address.AddressService;
import dev.moonjong.crmledger.address.JusoSearchData;
import dev.moonjong.crmledger.address.ParcelKey;
import dev.moonjong.crmledger.address.dto.Candidate;
import dev.moonjong.crmledger.building.BuildingHubClient;
import dev.moonjong.crmledger.building.BuildingService;
import dev.moonjong.crmledger.building.dto.BuildingResult;
import dev.moonjong.crmledger.common.ApiException;
import dev.moonjong.crmledger.common.RequestIds;
import dev.moonjong.crmledger.common.StatusCode;
import dev.moonjong.crmledger.common.StatusInfo;
import dev.moonjong.crmledger.common.Strings;
import dev.moonjong.crmledger.common.Times;
import dev.moonjong.crmledger.common.upstream.ApiCallRecord;
import dev.moonjong.crmledger.common.upstream.JsonBodies;
import dev.moonjong.crmledger.common.upstream.UpstreamResult;
import dev.moonjong.crmledger.history.LookupSource;
import dev.moonjong.crmledger.history.QueryType;
import dev.moonjong.crmledger.landuse.LandUseService;
import dev.moonjong.crmledger.landuse.VWorldClient;
import dev.moonjong.crmledger.landuse.dto.LandUseResult;
import dev.moonjong.crmledger.lookup.dto.AddressSearchResponse;
import dev.moonjong.crmledger.lookup.dto.BuildingLookupResponse;
import dev.moonjong.crmledger.lookup.dto.LandUseLookupResponse;
import dev.moonjong.crmledger.lookup.dto.LookupQuery;
import dev.moonjong.crmledger.lookup.dto.LookupResponse;
import dev.moonjong.crmledger.lookup.dto.Resolved;
import dev.moonjong.crmledger.property.PropertyRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/**
 * 조회 오케스트레이션(계획서 7.6). 이 클래스에는 트랜잭션을 걸지 않는다 — 외부 HTTP 호출 중에 DB 커넥션을 잡지 않기 위해서다.
 * 저장은 별도 빈 LookupPersistenceService(REQUIRES_NEW)로 분리했다. 같은 클래스 안에서 @Transactional 메서드를 부르면
 * 프록시를 거치지 않아 트랜잭션이 적용되지 않는(self-invocation) 함정을 피하려는 것이다.
 */
@Service
public class LookupService {

    public static final int CANDIDATE_COUNT = 10;
    private static final Logger log = LoggerFactory.getLogger(LookupService.class);

    private final AddressService addressService;
    private final BuildingService buildingService;
    private final LandUseService landUseService;
    private final LookupPersistenceService persistence;
    private final OfficialDocsProvider officialDocs;
    private final PropertyRepository propertyRepository;
    private final ExecutorService executor;
    private final Clock clock;

    public LookupService(AddressService addressService, BuildingService buildingService,
                         LandUseService landUseService, LookupPersistenceService persistence,
                         OfficialDocsProvider officialDocs, PropertyRepository propertyRepository,
                         @Qualifier("virtualExecutor") ExecutorService executor, Clock clock) {
        this.addressService = addressService;
        this.buildingService = buildingService;
        this.landUseService = landUseService;
        this.persistence = persistence;
        this.officialDocs = officialDocs;
        this.propertyRepository = propertyRepository;
        this.executor = executor;
        this.clock = clock;
    }

    /** HTTP 상태와 저장된 이력 id를 함께 돌려준다(이력 id는 저장 실패 시 null). */
    public record Outcome<T>(T body, int httpStatus, Long historyId) {
    }

    // ── /api/lookup?q= ──────────────────────────────────────────────

    public Outcome<LookupResponse> lookupByAddress(String q, LookupSource source, Long propertyId) {
        Ctx ctx = start(propertyId);
        UpstreamResult<JusoSearchData> juso = addressService.search(q, CANDIDATE_COUNT);
        ctx.calls.addAll(juso.claimCalls(Instant.now(clock)));
        AddressOutcome addr = addressService.interpret(q, juso);
        LookupQuery query = new LookupQuery(q, null);

        if (!addr.ok()) {
            return finishLookup(ctx, source, propertyId, QueryType.ADDRESS, q, query,
                    StatusInfo.of(addr.code(), addr.message()), null, List.of(), null, null,
                    juso.raw(), null, null, null);
        }
        if (addr.totalCount() >= 2) {
            return finishLookup(ctx, source, propertyId, QueryType.ADDRESS, q, query,
                    StatusInfo.of(StatusCode.NEED_SELECTION), null, addr.candidates(), null, null,
                    juso.raw(), null, null, null);
        }
        Candidate c = addr.candidates().get(0);
        ParcelKey parcel = new ParcelKey(c.sigunguCd(), c.bjdongCd(), c.platGbCd(), c.bun(), c.ji(), c.pnu());
        Resolved resolved = new Resolved(c.roadAddress(), c.jibunAddress(), c.buildingName(), c.zipCode(), c.admCd(),
                c.sigunguCd(), c.bjdongCd(), c.platGbCd(), c.platGbLabel(), c.bun(), c.ji(), c.pnu(),
                c.isApartmentComplex(), c.emdName(), c.buildingMgmtNo(), AddressService.SOURCE);
        FanOut f = fanOut(parcel, ctx);
        StatusInfo status = LookupStatusCalculator.calculate(f.building.status(), f.building.message(),
                f.landUse.status(), f.landUse.message());
        return finishLookup(ctx, source, propertyId, QueryType.ADDRESS, q, query, status, resolved, List.of(),
                f.building, f.landUse, juso.raw(), f.recap.raw(), f.title.raw(), f.landUseRaw.raw());
    }

    // ── /api/lookup?pnu= ────────────────────────────────────────────

    public Outcome<LookupResponse> lookupByPnu(String pnu, PnuHints hints, LookupSource source, Long propertyId) {
        Ctx ctx = start(propertyId);
        ParcelKey parcel = ParcelKey.fromPnu(pnu);
        FanOut f = fanOut(parcel, ctx);
        String jibun = Strings.blankToNull(hints.jibun());
        if (jibun == null) {
            jibun = jibunFromResponses(f);
        }
        boolean fromCandidate = Strings.blankToNull(hints.jibun()) != null || Strings.blankToNull(hints.road()) != null;
        Resolved resolved = new Resolved(Strings.blankToNull(hints.road()), jibun,
                Strings.blankToNull(hints.buildingName()), null, parcel.admCd(), parcel.sigunguCd(),
                parcel.bjdongCd(), parcel.platGbCd(), parcel.platGbLabel(), parcel.bun(), parcel.ji(), pnu,
                null, null, null, fromCandidate ? AddressService.SOURCE : "PNU 직접 입력");
        StatusInfo status = LookupStatusCalculator.calculate(f.building.status(), f.building.message(),
                f.landUse.status(), f.landUse.message());
        return finishLookup(ctx, source, propertyId, QueryType.PNU, pnu, new LookupQuery(null, pnu), status, resolved,
                List.of(), f.building, f.landUse, null, f.recap.raw(), f.title.raw(), f.landUseRaw.raw());
    }

    /** 주소 문자열 없이 PNU로 조회했을 때: 토지이용계획 ldCodeNm + mnnmSlno, 없으면 대장 platPlc. */
    private static String jibunFromResponses(FanOut f) {
        if (f.landUseRaw.success() && !f.landUseRaw.data().isEmpty()) {
            JsonNode first = f.landUseRaw.data().get(0);
            String ld = JsonBodies.text(first, "ldCodeNm");
            String no = JsonBodies.text(first, "mnnmSlno");
            // 실측(2026-12-26): VWorld mnnmSlno는 산 필지에도 "1-1"처럼 '산'을 빼고 준다. PNU 11번째 자리(2 = 산)로 붙인다.
            String itemPnu = JsonBodies.text(first, "pnu");
            if (no != null && !no.isEmpty() && !no.startsWith("산")
                    && itemPnu != null && itemPnu.length() == 19 && itemPnu.charAt(10) == '2') {
                no = "산" + no;
            }
            if (ld != null && !ld.isEmpty()) {
                return no == null || no.isEmpty() ? ld : ld + " " + no;
            }
        }
        for (UpstreamResult<List<JsonNode>> r : List.of(f.title, f.recap)) {
            if (r.success() && !r.data().isEmpty()) {
                String plc = JsonBodies.text(r.data().get(0), "platPlc");
                if (plc != null && !plc.isEmpty()) {
                    return plc;
                }
            }
        }
        return null;
    }

    // ── /api/address/search ─────────────────────────────────────────

    public Outcome<AddressSearchResponse> searchAddress(String q, int count, LookupSource source) {
        Ctx ctx = start(null);
        UpstreamResult<JusoSearchData> juso = addressService.search(q, count);
        ctx.calls.addAll(juso.claimCalls(Instant.now(clock)));
        AddressOutcome addr = addressService.interpret(q, juso);
        StatusInfo status = addr.ok()
                ? StatusInfo.of(StatusCode.OK, "주소 후보 " + addr.candidates().size() + "건을 찾았습니다.")
                : StatusInfo.of(addr.code(), addr.message());
        Map<String, JsonNode> raw = new LinkedHashMap<>();
        raw.put("juso", juso.raw());
        AddressSearchResponse body = new AddressSearchResponse(ctx.requestId, ctx.checkedAt, status,
                new AddressSearchResponse.Query(q), addr.candidates(), raw);
        LookupRecord rec = new LookupRecord(ctx.requestId, source, null, QueryType.ADDRESS, q, null, addr.candidates(),
                status, null, null, ctx.elapsed(), ctx.checkedAt.toInstant(), juso.raw(), null, null, null, ctx.calls);
        return new Outcome<>(body, status.code().httpStatus(), save(rec));
    }

    // ── /api/building ───────────────────────────────────────────────

    public Outcome<BuildingLookupResponse> building(ParcelKey parcel, LookupSource source) {
        Ctx ctx = start(null);
        CompletableFuture<UpstreamResult<List<JsonNode>>> recapF =
                async(() -> buildingService.fetchRecap(parcel), BuildingHubClient.SERVICE, BuildingHubClient.OP_RECAP);
        CompletableFuture<UpstreamResult<List<JsonNode>>> titleF =
                async(() -> buildingService.fetchTitle(parcel), BuildingHubClient.SERVICE, BuildingHubClient.OP_TITLE);
        UpstreamResult<List<JsonNode>> recap = recapF.join();
        UpstreamResult<List<JsonNode>> title = titleF.join();
        Instant now = Instant.now(clock);
        ctx.calls.addAll(recap.claimCalls(now));
        ctx.calls.addAll(title.claimCalls(now));
        BuildingResult building = buildingService.assemble(parcel, recap, title);
        StatusCode code = building.status().toStatusCode();
        StatusInfo status = StatusInfo.of(code, code == StatusCode.OK ? "건축물대장을 조회했습니다." : building.message());
        BuildingLookupResponse body = new BuildingLookupResponse(ctx.requestId, ctx.checkedAt, status,
                new BuildingLookupResponse.Query(parcel.pnu(), parcel.sigunguCd(), parcel.bjdongCd(), parcel.platGbCd(),
                        parcel.bun(), parcel.ji()), building);
        LookupRecord rec = new LookupRecord(ctx.requestId, source, null, QueryType.PNU,
                parcel.pnu() != null ? parcel.pnu() : parcel.cacheKey(), parcelOnly(parcel), List.of(), status,
                building, null, ctx.elapsed(), ctx.checkedAt.toInstant(), null, recap.raw(), title.raw(), null, ctx.calls);
        return new Outcome<>(body, code.httpStatus(), save(rec));
    }

    // ── /api/land-use ───────────────────────────────────────────────

    public Outcome<LandUseLookupResponse> landUse(String pnu, LookupSource source) {
        Ctx ctx = start(null);
        UpstreamResult<List<JsonNode>> lu =
                async(() -> landUseService.fetch(pnu), VWorldClient.SERVICE, VWorldClient.OPERATION).join();
        ctx.calls.addAll(lu.claimCalls(Instant.now(clock)));
        LandUseResult landUse = landUseService.assemble(pnu, lu);
        StatusCode code = landUse.status().toStatusCode();
        StatusInfo status = StatusInfo.of(code, code == StatusCode.OK ? "토지이용계획을 조회했습니다." : landUse.message());
        LandUseLookupResponse body = new LandUseLookupResponse(ctx.requestId, ctx.checkedAt, status,
                new LandUseLookupResponse.Query(pnu), landUse);
        LookupRecord rec = new LookupRecord(ctx.requestId, source, null, QueryType.PNU, pnu,
                parcelOnly(ParcelKey.fromPnu(pnu)), List.of(), status, null, landUse, ctx.elapsed(),
                ctx.checkedAt.toInstant(), null, null, null, lu.raw(), ctx.calls);
        return new Outcome<>(body, code.httpStatus(), save(rec));
    }

    // ── 내부 ───────────────────────────────────────────────────────

    private record FanOut(UpstreamResult<List<JsonNode>> recap, UpstreamResult<List<JsonNode>> title,
                          UpstreamResult<List<JsonNode>> landUseRaw, BuildingResult building, LandUseResult landUse) {
    }

    /** 총괄표제부·표제부·토지이용계획 3건을 가상 스레드로 동시에 호출하고, 각 future의 예외를 결과로 바꿔 실패를 격리한다. */
    private FanOut fanOut(ParcelKey parcel, Ctx ctx) {
        CompletableFuture<UpstreamResult<List<JsonNode>>> recapF =
                async(() -> buildingService.fetchRecap(parcel), BuildingHubClient.SERVICE, BuildingHubClient.OP_RECAP);
        CompletableFuture<UpstreamResult<List<JsonNode>>> titleF =
                async(() -> buildingService.fetchTitle(parcel), BuildingHubClient.SERVICE, BuildingHubClient.OP_TITLE);
        CompletableFuture<UpstreamResult<List<JsonNode>>> landF =
                async(() -> landUseService.fetch(parcel.pnu()), VWorldClient.SERVICE, VWorldClient.OPERATION);
        UpstreamResult<List<JsonNode>> recap = recapF.join();
        UpstreamResult<List<JsonNode>> title = titleF.join();
        UpstreamResult<List<JsonNode>> land = landF.join();
        Instant now = Instant.now(clock);
        ctx.calls.addAll(recap.claimCalls(now));
        ctx.calls.addAll(title.claimCalls(now));
        ctx.calls.addAll(land.claimCalls(now));
        return new FanOut(recap, title, land,
                buildingService.assemble(parcel, recap, title),
                landUseService.assemble(parcel.pnu(), land));
    }

    private <T> CompletableFuture<UpstreamResult<T>> async(Supplier<UpstreamResult<T>> supplier,
                                                           String service, String operation) {
        Map<String, String> mdc = MDC.getCopyOfContextMap();
        return CompletableFuture.supplyAsync(() -> {
            if (mdc != null) {
                MDC.setContextMap(mdc);
            }
            try {
                return supplier.get();
            } finally {
                MDC.clear();
            }
        }, executor).handle((result, ex) -> {
            if (ex != null) {
                log.error("upstream_unexpected requestId={} service={} op={}",
                        mdc == null ? null : mdc.get(RequestIds.MDC_KEY), service, operation, ex);
                return UpstreamResult.<T>unexpected(service, operation, Instant.now(clock));
            }
            return result;
        });
    }

    private Outcome<LookupResponse> finishLookup(Ctx ctx, LookupSource source, Long propertyId, QueryType type,
                                                 String queryText, LookupQuery query, StatusInfo status,
                                                 Resolved resolved, List<Candidate> candidates,
                                                 BuildingResult building, LandUseResult landUse,
                                                 JsonNode rawJuso, JsonNode rawRecap, JsonNode rawTitle,
                                                 JsonNode rawLanduse) {
        Map<String, JsonNode> raw = new LinkedHashMap<>();
        raw.put("juso", rawJuso);
        raw.put(BuildingHubClient.OP_RECAP, rawRecap);
        raw.put(BuildingHubClient.OP_TITLE, rawTitle);
        raw.put(VWorldClient.OPERATION, rawLanduse);
        ParcelKey parcel = resolved == null ? null : ParcelKey.fromPnu(resolved.pnu());
        int elapsed = ctx.elapsed();
        LookupResponse body = new LookupResponse(ctx.requestId, ctx.checkedAt, status, query, resolved, candidates,
                building == null ? null : building.withoutRaw(),
                landUse == null ? null : landUse.withoutRaw(),
                officialDocs.slots(parcel), raw, elapsed);
        LookupRecord rec = new LookupRecord(ctx.requestId, source, propertyId, type, queryText, resolved, candidates,
                status, building, landUse, elapsed, ctx.checkedAt.toInstant(), rawJuso, rawRecap, rawTitle, rawLanduse,
                ctx.calls);
        return new Outcome<>(body, status.code().httpStatus(), save(rec));
    }

    private static Resolved parcelOnly(ParcelKey p) {
        return new Resolved(null, null, null, null, p.admCd(), p.sigunguCd(), p.bjdongCd(), p.platGbCd(),
                p.platGbLabel(), p.bun(), p.ji(), p.pnu(), null, null, null, "필지 코드 직접 입력");
    }

    /** 원칙: 외부 조회 결과가 DB 저장보다 우선한다. 저장 예외는 응답을 깨지 않고 storage_error 로그로만 남긴다(E12). */
    private Long save(LookupRecord rec) {
        try {
            return persistence.save(rec);
        } catch (Exception e) {
            log.error("storage_error requestId={} error={}", rec.requestId(), e.toString());
            return null;
        }
    }

    private Ctx start(Long propertyId) {
        if (propertyId != null) {
            boolean exists;
            try {
                exists = propertyRepository.existsById(propertyId);
            } catch (Exception e) {
                // DB 장애 시에도 조회는 계속한다(저장 단계에서 storage_error로 남는다).
                log.warn("storage_error requestId={} error={}", RequestIds.current(), e.toString());
                exists = true;
            }
            if (!exists) {
                throw new ApiException.NotFoundException("매물을 찾지 못했습니다.");
            }
        }
        return new Ctx(RequestIds.current(), Times.now(clock), System.nanoTime(), new ArrayList<>());
    }

    private record Ctx(String requestId, OffsetDateTime checkedAt, long startedNanos, List<ApiCallRecord> calls) {
        int elapsed() {
            return (int) ((System.nanoTime() - startedNanos) / 1_000_000);
        }
    }

    /** 상태가 OK/PARTIAL이면 성공으로 본다(배치 항목 판정용). */
    public static boolean answered(StatusCode code) {
        return code == StatusCode.OK || code == StatusCode.PARTIAL;
    }
}
