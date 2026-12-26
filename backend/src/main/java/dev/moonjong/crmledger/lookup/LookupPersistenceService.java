package dev.moonjong.crmledger.lookup;

import dev.moonjong.crmledger.address.dto.Candidate;
import dev.moonjong.crmledger.building.dto.BuildingResult;
import dev.moonjong.crmledger.building.dto.BuildingSummary;
import dev.moonjong.crmledger.building.dto.BuildingTitleRow;
import dev.moonjong.crmledger.common.Strings;
import dev.moonjong.crmledger.common.upstream.ApiCallRecord;
import dev.moonjong.crmledger.history.ApiCallLog;
import dev.moonjong.crmledger.history.ApiCallLogRepository;
import dev.moonjong.crmledger.history.BuildingSnapshot;
import dev.moonjong.crmledger.history.BuildingTitle;
import dev.moonjong.crmledger.history.LandUseItem;
import dev.moonjong.crmledger.history.LandUseSnapshot;
import dev.moonjong.crmledger.history.LookupCandidate;
import dev.moonjong.crmledger.history.LookupHistory;
import dev.moonjong.crmledger.history.LookupHistoryRepository;
import dev.moonjong.crmledger.history.TitleKind;
import dev.moonjong.crmledger.landuse.dto.LandUseItemRow;
import dev.moonjong.crmledger.landuse.dto.LandUseResult;
import dev.moonjong.crmledger.lookup.dto.Resolved;
import dev.moonjong.crmledger.property.PropertyRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 조회 1건을 짧은 쓰기 트랜잭션 하나로 저장한다(계획서 7.6 5단계):
 * history + candidates + snapshot + titles + items + api_call_log, 그리고 매물의 확정 PNU·주소 반영.
 * REQUIRES_NEW·timeout 5초. 예외는 호출하는 쪽(LookupService.save)이 잡아 storage_error 로그만 남긴다.
 */
@Service
public class LookupPersistenceService {

    private final LookupHistoryRepository historyRepository;
    private final ApiCallLogRepository apiCallLogRepository;
    private final PropertyRepository propertyRepository;

    public LookupPersistenceService(LookupHistoryRepository historyRepository,
                                    ApiCallLogRepository apiCallLogRepository,
                                    PropertyRepository propertyRepository) {
        this.historyRepository = historyRepository;
        this.apiCallLogRepository = apiCallLogRepository;
        this.propertyRepository = propertyRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, timeout = 5)
    public Long save(LookupRecord rec) {
        LookupHistory h = LookupHistory.create();
        h.setRequestId(rec.requestId());
        h.setSource(rec.source());
        h.setPropertyId(rec.propertyId());
        h.setQueryType(rec.queryType());
        h.setQueryText(Strings.cut(rec.queryText(), 300));
        Resolved r = rec.resolved();
        if (r != null) {
            h.setSelectedPnu(r.pnu());
            h.setRoadAddress(Strings.cut(r.roadAddress(), 300));
            h.setJibunAddress(Strings.cut(r.jibunAddress(), 300));
            h.setBuildingName(Strings.cut(r.buildingName(), 200));
            h.setZipCode(Strings.cut(r.zipCode(), 10));
            h.setAdmCd(r.admCd());
            h.setSigunguCd(r.sigunguCd());
            h.setBjdongCd(r.bjdongCd());
            h.setPlatGbCd(r.platGbCd());
            h.setBun(r.bun());
            h.setJi(r.ji());
            h.setIsApartmentComplex(Strings.cut(r.isApartmentComplex(), 1));
        }
        h.setStatusCode(rec.status().code());
        h.setStatusMessage(Strings.cut(rec.status().message(), 500));
        h.setBuildingStatus(rec.building() == null ? null : rec.building().status());
        h.setLandUseStatus(rec.landUse() == null ? null : rec.landUse().status());
        h.setElapsedMs(rec.elapsedMs());
        h.setCheckedAt(rec.checkedAt());
        h.setRawJuso(rec.rawJuso());
        h.setRawRecap(rec.rawRecap());
        h.setRawTitle(rec.rawTitle());
        h.setRawLanduse(rec.rawLanduse());
        h.setStorageOk(true);

        int seq = 1;
        for (Candidate c : rec.candidates() == null ? List.<Candidate>of() : rec.candidates()) {
            LookupCandidate lc = LookupCandidate.create();
            lc.setSeq(seq++);
            lc.setRoadAddress(Strings.cut(c.roadAddress(), 300));
            lc.setJibunAddress(Strings.cut(c.jibunAddress(), 300));
            lc.setBuildingName(Strings.cut(c.buildingName(), 200));
            lc.setZipCode(Strings.cut(c.zipCode(), 10));
            lc.setPnu(c.pnu());
            lc.setAdmCd(c.admCd());
            lc.setPlatGbCd(c.platGbCd());
            lc.setBun(c.bun());
            lc.setJi(c.ji());
            lc.setRaw(c.raw());
            h.addCandidate(lc);
        }
        if (rec.building() != null) {
            h.attachBuildingSnapshot(buildingSnapshot(rec.building()));
        }
        if (rec.landUse() != null) {
            h.attachLandUseSnapshot(landUseSnapshot(rec.landUse()));
        }
        historyRepository.save(h);

        for (ApiCallRecord c : rec.calls()) {
            ApiCallLog log = ApiCallLog.create();
            log.setRequestId(rec.requestId());
            log.setService(c.service());
            log.setOperation(c.operation());
            log.setHttpStatus(c.httpStatus());
            log.setResultCode(Strings.cut(c.resultCode(), 20));
            log.setItemCount(c.itemCount());
            log.setElapsedMs(c.elapsedMs());
            log.setErrorCode(c.errorCode());
            log.setCalledAt(c.calledAt());
            apiCallLogRepository.save(log);
        }

        if (rec.propertyId() != null && r != null) {
            propertyRepository.findById(rec.propertyId()).ifPresent(p -> {
                p.setPnu(r.pnu());
                if (r.roadAddress() != null) {
                    p.setRoadAddress(Strings.cut(r.roadAddress(), 300));
                }
                if (r.jibunAddress() != null) {
                    p.setJibunAddress(Strings.cut(r.jibunAddress(), 300));
                }
                p.setUpdatedAt(rec.checkedAt());
            });
        }
        return h.getId();
    }

    private static BuildingSnapshot buildingSnapshot(BuildingResult b) {
        BuildingSnapshot s = BuildingSnapshot.create();
        s.setStatus(b.status());
        s.setSummaryBasis(b.summaryBasis());
        s.setMessage(Strings.cut(b.message(), 500));
        s.setExcludedCount(b.excludedCount());
        BuildingSummary m = b.summary();
        if (m != null) {
            s.setBldNm(Strings.cut(m.bldNm(), 200));
            s.setRegstrGb(Strings.cut(m.regstrGb(), 50));
            s.setRegstrKind(Strings.cut(m.regstrKind(), 50));
            s.setMainPurps(Strings.cut(m.mainPurps(), 100));
            s.setEtcPurps(Strings.cut(m.etcPurps(), 500));
            s.setStrct(Strings.cut(m.strct(), 100));
            s.setRoof(Strings.cut(m.roof(), 100));
            s.setPlatPlc(Strings.cut(m.platPlc(), 300));
            s.setNewPlatPlc(Strings.cut(m.newPlatPlc(), 300));
            s.setPlatArea(m.platArea());
            s.setArchArea(m.archArea());
            s.setTotArea(m.totArea());
            s.setVlRatEstmTotArea(m.vlRatEstmTotArea());
            s.setTotDongTotArea(m.totDongTotArea());
            s.setBcRat(m.bcRat());
            s.setVlRat(m.vlRat());
            s.setHeit(m.heit());
            s.setGrndFlrCnt(m.grndFlrCnt());
            s.setUgrndFlrCnt(m.ugrndFlrCnt());
            s.setHhldCnt(m.hhldCnt());
            s.setFmlyCnt(m.fmlyCnt());
            s.setHoCnt(m.hoCnt());
            s.setAtchBldCnt(m.atchBldCnt());
            s.setRideUseElvtCnt(m.rideUseElvtCnt());
            s.setUseAprDay(date(m.useAprDay()));
            s.setPmsDay(date(m.pmsDay()));
            s.setStcnsDay(date(m.stcnsDay()));
            s.setCrtnDay(date(m.crtnDay()));
            s.setRserthqkDsgnApply(Strings.cut(m.rserthqkDsgnApply(), 50));
            s.setRserthqkAblty(Strings.cut(m.rserthqkAblty(), 50));
        }
        for (BuildingTitleRow row : b.recap()) {
            s.addTitle(title(TitleKind.RECAP, row));
        }
        for (BuildingTitleRow row : b.titles()) {
            s.addTitle(title(TitleKind.TITLE, row));
        }
        return s;
    }

    private static BuildingTitle title(TitleKind kind, BuildingTitleRow row) {
        BuildingTitle t = BuildingTitle.create();
        t.setKind(kind);
        t.setBldNm(Strings.cut(row.bldNm(), 200));
        t.setDongNm(Strings.cut(row.dongNm(), 100));
        t.setMainPurps(Strings.cut(row.mainPurps(), 100));
        t.setPlatPlc(Strings.cut(row.platPlc(), 300));
        t.setNewPlatPlc(Strings.cut(row.newPlatPlc(), 300));
        t.setPlatArea(row.platArea());
        t.setTotArea(row.totArea());
        t.setGrndFlrCnt(row.grndFlrCnt());
        t.setUgrndFlrCnt(row.ugrndFlrCnt());
        t.setUseAprDay(date(row.useAprDay()));
        t.setRaw(row.raw());
        return t;
    }

    private static LandUseSnapshot landUseSnapshot(LandUseResult l) {
        LandUseSnapshot s = LandUseSnapshot.create();
        s.setStatus(l.status());
        s.setPnu(l.pnu());
        s.setRepresentative(Strings.cut(String.join(",", l.representative()), 200));
        s.setUpdatedAt(date(l.updatedAt()));
        s.setMessage(Strings.cut(l.message(), 500));
        int seq = 1;
        for (LandUseItemRow row : l.items()) {
            LandUseItem i = LandUseItem.create();
            i.setSeq(seq++);
            i.setName(Strings.cut(row.name(), 200));
            i.setCode(Strings.cut(row.code(), 20));
            i.setCnflc(Strings.cut(row.cnflc(), 10));
            i.setUpdated(date(row.updated()));
            s.addItem(i);
        }
        return s;
    }

    /** "YYYY-MM-DD" 또는 "YYYYMMDD" → LocalDate. 해석 불가면 null. */
    static LocalDate date(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String v = s.trim();
        try {
            if (v.matches("\\d{8}")) {
                return LocalDate.parse(v, java.time.format.DateTimeFormatter.BASIC_ISO_DATE);
            }
            return LocalDate.parse(v.length() > 10 ? v.substring(0, 10) : v);
        } catch (Exception e) {
            return null;
        }
    }
}
