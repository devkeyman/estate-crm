package dev.moonjong.crmledger.landuse;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.common.ServiceStatus;
import dev.moonjong.crmledger.common.upstream.HttpOutcome;
import dev.moonjong.crmledger.common.upstream.UpstreamFailure;
import dev.moonjong.crmledger.common.upstream.UpstreamResult;
import dev.moonjong.crmledger.landuse.dto.LandUseItemRow;
import dev.moonjong.crmledger.landuse.dto.LandUseResult;
import dev.moonjong.crmledger.support.Fixtures;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 계획서 4.4 방어적 파싱·표시 규칙 확인. */
class LandUseParsingTest {

    private static final String PNU = "1126010200100830008";
    private final LandUseService service = new LandUseService(null);

    private static UpstreamResult<List<JsonNode>> ok(String fixture) {
        VWorldClient.PageResult pr = VWorldClient.interpret(Fixtures.ok(fixture));
        assertThat(pr.failure()).isNull();
        return UpstreamResult.success(pr.items(), pr.resultCode(), pr.raw(), List.of());
    }

    @Test
    void 상봉동_10건은_중복제거_후_포함_먼저_저촉_다음() {
        VWorldClient.PageResult pr = VWorldClient.interpret(Fixtures.ok("landuse_sangbong_10.json"));
        assertThat(pr.items()).hasSize(10);
        assertThat(pr.totalCount()).isEqualTo(10);   // "10" 문자열 → 정수
        LandUseResult r = service.assemble(PNU, ok("landuse_sangbong_10.json"));
        assertThat(r.status()).isEqualTo(ServiceStatus.OK);
        assertThat(r.items()).hasSize(9);
        assertThat(r.items()).extracting(LandUseItemRow::cnflc)
                .containsExactly("포함", "포함", "포함", "포함", "포함", "포함", "포함", "저촉", "저촉");
        assertThat(r.representative()).containsExactly("일반상업지역");
        assertThat(r.included()).contains("도시지역", "일반상업지역").doesNotContain("건축선");
        assertThat(r.conflict()).containsExactly("건축선", "대로3류");
        assertThat(r.updatedAt()).isEqualTo("2022-07-14");
        assertThat(r.raw()).isNotNull();
        assertThat(r.warnings()).isEmpty();
    }

    @Test
    void 영건은_NOT_FOUND() {
        LandUseResult r = service.assemble(PNU, ok("landuse_empty.json"));
        assertThat(r.status()).isEqualTo(ServiceStatus.NOT_FOUND);
        assertThat(r.message()).isEqualTo("토지이용계획 정보가 없습니다.");
    }

    @Test
    void INCORRECT_KEY는_AUTH_ERROR() {
        VWorldClient.PageResult pr = VWorldClient.interpret(Fixtures.ok("landuse_incorrect_key.json"));
        assertThat(pr.failure()).isEqualTo(UpstreamFailure.AUTH_ERROR);
        assertThat(pr.resultCode()).isEqualTo("INCORRECT_KEY");
        String numeric = "{\"landUses\":{\"resultCode\":\"24\",\"resultMsg\":\"OVER_REQUEST_LIMIT\"}}";
        assertThat(VWorldClient.interpret(new HttpOutcome(200, numeric.getBytes(), false, null, 1, 1)).failure())
                .isEqualTo(UpstreamFailure.RATE_LIMITED);
        String notFound = "{\"response\":{\"status\":\"NOT_FOUND\"}}";
        VWorldClient.PageResult nf = VWorldClient.interpret(new HttpOutcome(200, notFound.getBytes(), false, null, 1, 1));
        assertThat(nf.failure()).isNull();
        assertThat(nf.items()).isEmpty();
        assertThat(VWorldClient.interpret(Fixtures.status(500, null)).failure()).isEqualTo(UpstreamFailure.ERROR);
        assertThat(VWorldClient.interpret(Fixtures.timeout()).failure()).isEqualTo(UpstreamFailure.TIMEOUT);
    }

    @Test
    void 루트키가_달라도_field를_찾고_객체1개는_리스트로() {
        VWorldClient.PageResult pr = VWorldClient.interpret(Fixtures.ok("landuse_alt_root_single.json"));
        assertThat(pr.items()).hasSize(1);
        assertThat(service.assemble(PNU, ok("landuse_alt_root_single.json")).items().get(0).name()).isEqualTo("도시지역");
    }

    @Test
    void 응답_pnu가_다르면_MISMATCH() {
        LandUseResult r = service.assemble(PNU, ok("landuse_mismatch.json"));
        assertThat(r.status()).isEqualTo(ServiceStatus.MISMATCH);
        assertThat(r.items()).isEmpty();
    }

    @Test
    void 대표용도지역_세부정도() {
        assertThat(LandUseService.specificity("UQA01X")).isEqualTo(1);
        assertThat(LandUseService.specificity("UQA220")).isEqualTo(2);
        assertThat(LandUseService.specificity("UQA111")).isEqualTo(3);
        List<LandUseItemRow> noUqa = List.of(new LandUseItemRow("건축선", "ZA0013", "저촉", null),
                new LandUseItemRow("과밀억제권역", "X", "포함", null), new LandUseItemRow("녹지지역", "Y", "포함", null));
        assertThat(LandUseService.representative(noUqa)).containsExactly("녹지지역");
    }
}
