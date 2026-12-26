package dev.moonjong.crmledger.history;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.batch.BatchService;
import dev.moonjong.crmledger.building.dto.BuildingSummary;
import dev.moonjong.crmledger.common.ApiException;
import dev.moonjong.crmledger.common.PageResponse;
import dev.moonjong.crmledger.common.StatusCode;
import dev.moonjong.crmledger.common.Times;
import dev.moonjong.crmledger.history.dto.AdminSummary;
import dev.moonjong.crmledger.history.dto.LookupDetail;
import dev.moonjong.crmledger.history.dto.LookupRow;
import dev.moonjong.crmledger.history.dto.LookupSearchCondition;
import dev.moonjong.crmledger.status.ApiStatusService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 수집 이력 목록·상세·대시보드(읽기 전용 트랜잭션, OSIV 끔 → 서비스 안에서 DTO로 변환). */
@Service
public class HistoryService {

    /** 대시보드 실패 집계에서 실패로 보지 않는 상태. */
    static final List<StatusCode> NON_FAILURE = List.of(StatusCode.OK, StatusCode.PARTIAL, StatusCode.NEED_SELECTION);

    private final HistoryQueryRepository queryRepository;
    private final LookupHistoryRepository historyRepository;
    private final ApiCallLogRepository apiCallLogRepository;
    private final ApiStatusService apiStatusService;
    private final BatchService batchService;
    private final Clock clock;

    public HistoryService(HistoryQueryRepository queryRepository, LookupHistoryRepository historyRepository,
                          ApiCallLogRepository apiCallLogRepository, ApiStatusService apiStatusService,
                          BatchService batchService, Clock clock) {
        this.queryRepository = queryRepository;
        this.historyRepository = historyRepository;
        this.apiCallLogRepository = apiCallLogRepository;
        this.apiStatusService = apiStatusService;
        this.batchService = batchService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<LookupRow> search(LookupSearchCondition condition, int page, int size) {
        return PageResponse.of(queryRepository.search(condition,
                PageRequest.of(page, size, Sort.by(Sort.Order.desc("checkedAt"), Sort.Order.desc("id")))), LookupRow::of);
    }

    @Transactional(readOnly = true)
    public LookupDetail detail(Long id) {
        LookupHistory h = historyRepository.findDetailById(id)
                .orElseThrow(() -> new ApiException.NotFoundException("수집 이력을 찾지 못했습니다."));
        List<LookupDetail.CandidateRow> candidates = h.getCandidates().stream()
                .map(c -> new LookupDetail.CandidateRow(c.getSeq(), c.getRoadAddress(), c.getJibunAddress(),
                        c.getBuildingName(), c.getZipCode(), c.getPnu(), c.getAdmCd(), c.getPlatGbCd(), c.getBun(),
                        c.getJi()))
                .toList();
        BuildingSnapshot b = h.getBuildingSnapshot();
        LookupDetail.BuildingView building = b == null ? null : new LookupDetail.BuildingView(
                b.getStatus(), b.getSummaryBasis(), b.getMessage(), b.getExcludedCount(), summary(b),
                b.getTitles().stream().map(t -> new LookupDetail.TitleView(t.getKind(), t.getBldNm(), t.getDongNm(),
                        t.getMainPurps(), t.getPlatPlc(), t.getNewPlatPlc(), t.getPlatArea(), t.getTotArea(),
                        t.getGrndFlrCnt(), t.getUgrndFlrCnt(), str(t.getUseAprDay()))).toList());
        LandUseSnapshot l = h.getLandUseSnapshot();
        LookupDetail.LandUseView landUse = l == null ? null : new LookupDetail.LandUseView(
                l.getStatus(), l.getPnu(),
                l.getRepresentative() == null || l.getRepresentative().isBlank() ? List.of()
                        : Arrays.asList(l.getRepresentative().split(",")),
                str(l.getUpdatedAt()), l.getMessage(),
                l.getItems().stream().map(i -> new LookupDetail.LandUseItemView(i.getSeq(), i.getName(), i.getCode(),
                        i.getCnflc(), str(i.getUpdated()))).toList());
        List<LookupDetail.ApiCallView> calls = apiCallLogRepository.findByRequestIdOrderByIdAsc(h.getRequestId())
                .stream().map(a -> new LookupDetail.ApiCallView(a.getService(), a.getOperation(), a.getHttpStatus(),
                        a.getResultCode(), a.getItemCount(), a.getElapsedMs(), a.getErrorCode(),
                        Times.kst(a.getCalledAt())))
                .toList();
        Map<String, JsonNode> raw = new LinkedHashMap<>();
        raw.put("juso", h.getRawJuso());
        raw.put("getBrRecapTitleInfo", h.getRawRecap());
        raw.put("getBrTitleInfo", h.getRawTitle());
        raw.put("getLandUseAttr", h.getRawLanduse());
        LookupRow r = LookupRow.of(h);
        return new LookupDetail(r.id(), r.requestId(), r.source(), r.propertyId(), r.queryType(), r.queryText(),
                r.selectedPnu(), r.roadAddress(), r.jibunAddress(), r.statusCode(), r.statusMessage(),
                r.buildingStatus(), r.landUseStatus(), r.elapsedMs(), r.checkedAt(),
                h.getBuildingName(), h.getZipCode(), h.getAdmCd(), h.getSigunguCd(), h.getBjdongCd(), h.getPlatGbCd(),
                h.getBun(), h.getJi(), h.getIsApartmentComplex(), h.getStorageOk(),
                candidates, building, landUse, calls, raw);
    }

    @Transactional(readOnly = true)
    public AdminSummary summary() {
        Instant now = Instant.now(clock);
        Instant todayStart = LocalDate.now(clock.withZone(Times.ZONE)).atStartOfDay(Times.ZONE).toInstant();
        Map<String, Long> statusCounts = new LinkedHashMap<>();
        for (Object[] row : historyRepository.countByStatusSince(todayStart)) {
            statusCounts.put(((StatusCode) row[0]).name(), (Long) row[1]);
        }
        return new AdminSummary(
                historyRepository.countByCheckedAtGreaterThanEqual(todayStart),
                statusCounts,
                historyRepository.countFailuresSince(now.minus(Duration.ofHours(24)),
                        NON_FAILURE),
                batchService.latest(),
                apiStatusService.latest(),
                historyRepository.findTop10ByOrderByCheckedAtDescIdDesc().stream().map(LookupRow::of).toList(),
                historyRepository.findTop5ByStatusCodeNotInOrderByCheckedAtDescIdDesc(NON_FAILURE).stream()
                        .map(LookupRow::of).toList());
    }

    private static BuildingSummary summary(BuildingSnapshot b) {
        if (b.getBldNm() == null && b.getMainPurps() == null && b.getTotArea() == null && b.getSummaryBasis() == null) {
            return null;
        }
        return new BuildingSummary(b.getBldNm(), b.getRegstrGb(), b.getRegstrKind(), b.getMainPurps(), b.getEtcPurps(),
                b.getStrct(), b.getRoof(), b.getPlatArea(), b.getArchArea(), b.getTotArea(), b.getBcRat(), b.getVlRat(),
                b.getVlRatEstmTotArea(), b.getTotDongTotArea(), b.getGrndFlrCnt(), b.getUgrndFlrCnt(), b.getHhldCnt(),
                b.getFmlyCnt(), b.getHoCnt(), b.getAtchBldCnt(), b.getRideUseElvtCnt(), b.getHeit(),
                str(b.getUseAprDay()), str(b.getPmsDay()), str(b.getStcnsDay()), str(b.getCrtnDay()),
                b.getRserthqkDsgnApply(), b.getRserthqkAblty(), b.getPlatPlc(), b.getNewPlatPlc());
    }

    private static String str(LocalDate d) {
        return d == null ? null : d.toString();
    }
}
