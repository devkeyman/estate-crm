package dev.moonjong.crmledger.building;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.address.ParcelKey;
import dev.moonjong.crmledger.building.dto.BuildingResult;
import dev.moonjong.crmledger.building.dto.BuildingSummary;
import dev.moonjong.crmledger.common.ServiceStatus;
import dev.moonjong.crmledger.common.upstream.UpstreamFailure;
import dev.moonjong.crmledger.common.upstream.UpstreamResult;
import dev.moonjong.crmledger.support.Fixtures;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 계획서 4.3 파싱 함정 1~7 확인. */
class BuildingHubParsingTest {

    private static final ParcelKey PARCEL = ParcelKey.fromPnu("1144012700115950000");
    private final BuildingService service = new BuildingService(null);

    private static UpstreamResult<List<JsonNode>> ok(String fixture) {
        BuildingHubClient.PageResult pr = BuildingHubClient.interpret(Fixtures.ok(fixture));
        assertThat(pr.failure()).isNull();
        return UpstreamResult.success(pr.items(), pr.resultCode(), pr.raw(), List.of());
    }

    @Test
    void 함정1_0건은_빈문자열_또는_빈배열이고_NOT_FOUND() {
        assertThat(BuildingHubClient.interpret(Fixtures.ok("bldr_recap_empty_string.json")).items()).isEmpty();
        assertThat(BuildingHubClient.interpret(Fixtures.ok("bldr_title_empty_array.json")).items()).isEmpty();
        BuildingResult r = service.assemble(PARCEL, ok("bldr_recap_empty_string.json"), ok("bldr_title_empty_array.json"));
        assertThat(r.status()).isEqualTo(ServiceStatus.NOT_FOUND);
        assertThat(r.message()).isEqualTo("등록된 건축물대장이 없습니다.");
        assertThat(r.raw()).containsKeys("getBrRecapTitleInfo", "getBrTitleInfo");
    }

    @Test
    void 함정2_1건은_객체로_와도_배열로_정규화() {
        BuildingHubClient.PageResult pr = BuildingHubClient.interpret(Fixtures.ok("bldr_title_single_object.json"));
        assertThat(pr.items()).hasSize(1);
        assertThat(pr.totalCount()).isEqualTo(1);
    }

    @Test
    void 다건_배열() {
        assertThat(BuildingHubClient.interpret(Fixtures.ok("bldr_title_multi.json")).items()).hasSize(3);
    }

    @Test
    void 함정3_HTTP200이어도_resultCode_99는_오류() {
        BuildingHubClient.PageResult pr = BuildingHubClient.interpret(Fixtures.ok("bldr_result_99.json"));
        assertThat(pr.failure()).isEqualTo(UpstreamFailure.ERROR);
        assertThat(pr.resultCode()).isEqualTo("99");
    }

    @Test
    void 함정4_인증오류_봉투는_AUTH_ERROR_JSON과_XML_모두() {
        BuildingHubClient.PageResult json = BuildingHubClient.interpret(Fixtures.status(401, "bldr_error_30.json"));
        assertThat(json.failure()).isEqualTo(UpstreamFailure.AUTH_ERROR);
        assertThat(json.resultCode()).isEqualTo("30");
        BuildingHubClient.PageResult xml = BuildingHubClient.interpret(Fixtures.ok("bldr_error_30.xml"));
        assertThat(xml.failure()).isEqualTo(UpstreamFailure.AUTH_ERROR);
        assertThat(xml.raw().isTextual()).isTrue();
        assertThat(BuildingHubClient.interpret(Fixtures.status(429, null)).failure()).isEqualTo(UpstreamFailure.RATE_LIMITED);
        assertThat(BuildingHubClient.interpret(Fixtures.status(503, null)).failure()).isEqualTo(UpstreamFailure.ERROR);
        assertThat(BuildingHubClient.interpret(Fixtures.timeout()).failure()).isEqualTo(UpstreamFailure.TIMEOUT);
    }

    @Test
    void 함정5_6_bun_ji_0채움_비교와_0과_결측_구분() {
        BuildingResult r = service.assemble(PARCEL, ok("bldr_recap_empty_string.json"), ok("bldr_title_single_object.json"));
        assertThat(r.status()).isEqualTo(ServiceStatus.OK);
        assertThat(r.summaryBasis()).isEqualTo("표제부");
        BuildingSummary s = r.summary();
        assertThat(s.bldNm()).isEqualTo("한국지역정보개발원(KLID Tower)");
        assertThat(s.vlRat()).isEqualByComparingTo(BigDecimal.ZERO);   // "0" → 0
        assertThat(s.vlRatEstmTotArea()).isNull();                       // "" → null
        assertThat(s.hhldCnt()).isZero();
        assertThat(s.fmlyCnt()).isNull();
        assertThat(s.grndFlrCnt()).isEqualTo(20);                        // 숫자 그대로
        assertThat(s.totArea()).isEqualByComparingTo("40000.25");
        assertThat(s.useAprDay()).isEqualTo("2012-08-30");               // YYYYMMDD → YYYY-MM-DD
        assertThat(s.stcnsDay()).isNull();
        assertThat(s.crtnDay()).isNull();                                // 존재하지 않는 날짜(20150000)
        assertThat(s.rserthqkDsgnApply()).isEqualTo("적용");
        assertThat(s.rserthqkAblty()).isNull();
    }

    @Test
    void 함정7_위반건축물_필드는_요약에_없다() {
        assertThat(BuildingSummary.class.getRecordComponents())
                .extracting(c -> c.getName().toLowerCase())
                .noneMatch(n -> n.contains("viol"));
    }

    @Test
    void 총괄표제부가_있으면_요약은_총괄표제부_기준이고_일부_불일치는_제외() {
        BuildingResult r = service.assemble(PARCEL, ok("bldr_recap_single.json"), ok("bldr_title_multi.json"));
        assertThat(r.status()).isEqualTo(ServiceStatus.OK);
        assertThat(r.summaryBasis()).isEqualTo("총괄표제부");
        assertThat(r.summary().regstrGb()).isEqualTo("집합");
        assertThat(r.summary().bcRat()).isEqualByComparingTo("19.0");
        assertThat(r.titles()).extracting(t -> t.dongNm()).containsExactly("101동", "102동");
        assertThat(r.recap()).hasSize(1);
        assertThat(r.excludedCount()).isEqualTo(1);
        assertThat(r.warnings()).contains("일부 응답이 요청 필지와 달라 제외했습니다 1건");
    }

    @Test
    void 전부_불일치면_MISMATCH이고_결과를_비운다() {
        BuildingResult r = service.assemble(PARCEL, ok("bldr_recap_empty_string.json"), ok("bldr_title_mismatch.json"));
        assertThat(r.status()).isEqualTo(ServiceStatus.MISMATCH);
        assertThat(r.summary()).isNull();
        assertThat(r.titles()).isEmpty();
        assertThat(r.excludedCount()).isEqualTo(1);
        assertThat(r.raw().get("getBrTitleInfo")).isNotNull();
    }

    @Test
    void 한쪽_오퍼레이션_실패는_서비스_오류() {
        UpstreamResult<List<JsonNode>> failed = UpstreamResult.failure(UpstreamFailure.AUTH_ERROR, "30", "인증 실패",
                null, List.of());
        BuildingResult r = service.assemble(PARCEL, failed, ok("bldr_title_single_object.json"));
        assertThat(r.status()).isEqualTo(ServiceStatus.AUTH_ERROR);
        BuildingResult nc = service.assemble(PARCEL, UpstreamResult.notConfigured("키 없음"), UpstreamResult.notConfigured("키 없음"));
        assertThat(nc.status()).isEqualTo(ServiceStatus.NOT_CONFIGURED);
        assertThat(nc.message()).isEqualTo("키 없음");
    }
}
