package dev.moonjong.crmledger.address;

import static org.assertj.core.api.Assertions.assertThat;

import dev.moonjong.crmledger.address.dto.Candidate;
import dev.moonjong.crmledger.common.StatusCode;
import dev.moonjong.crmledger.common.upstream.UpstreamFailure;
import dev.moonjong.crmledger.common.upstream.UpstreamResult;
import dev.moonjong.crmledger.support.Fixtures;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class JusoInterpretTest {

    private final AddressService service = new AddressService(null);
    private final Instant now = Instant.parse("2026-12-27T01:00:00Z");

    @Test
    void 정상_1건() {
        UpstreamResult<JusoSearchData> r = JusoClient.interpret(Fixtures.ok("juso_seongam301.json"), now);
        assertThat(r.success()).isTrue();
        assertThat(r.data().totalCount()).isEqualTo(1);
        assertThat(r.calls()).singleElement().satisfies(c -> {
            assertThat(c.service()).isEqualTo("JUSO");
            assertThat(c.itemCount()).isEqualTo(1);
            assertThat(c.errorCode()).isNull();
        });
        AddressOutcome o = service.interpret("서울특별시 마포구 성암로 301", r);
        assertThat(o.code()).isEqualTo(StatusCode.OK);
        Candidate c = o.candidates().get(0);
        assertThat(c.jibunAddress()).isEqualTo("서울특별시 마포구 상암동 1595");
        assertThat(c.pnu()).isEqualTo("1144012700115950000");
        assertThat(c.platGbLabel()).isEqualTo("대지");
        assertThat(c.raw().path("bdNm").asText()).isEqualTo("한국지역정보개발원(KLID Tower)");
    }

    @Test
    void totalCount_0은_오류가_아니라_NOT_FOUND() {
        UpstreamResult<JusoSearchData> r = JusoClient.interpret(Fixtures.ok("juso_notfound.json"), now);
        assertThat(r.success()).isTrue();
        assertThat(service.interpret("서울특별시 강남구 테헤란로 9999", r).code()).isEqualTo(StatusCode.NOT_FOUND);
    }

    @Test
    void E0001은_AUTH_ERROR() {
        UpstreamResult<JusoSearchData> r = JusoClient.interpret(Fixtures.ok("juso_error_E0001.json"), now);
        assertThat(r.failure()).isEqualTo(UpstreamFailure.AUTH_ERROR);
        assertThat(r.resultCode()).isEqualTo("E0001");
        assertThat(service.interpret("x", r).code()).isEqualTo(StatusCode.AUTH_ERROR);
    }

    @Test
    void E0006은_INVALID_INPUT과_안내문구() {
        UpstreamResult<JusoSearchData> r = JusoClient.interpret(Fixtures.ok("juso_error_E0006.json"), now);
        assertThat(r.failure()).isEqualTo(UpstreamFailure.INVALID_INPUT);
        AddressOutcome o = service.interpret("서울", r);
        assertThat(o.code()).isEqualTo(StatusCode.INVALID_INPUT);
        assertThat(o.message()).isEqualTo("시·도·시군구·도로명까지 입력해 주세요");
    }

    @Test
    void 그밖의_오류코드와_HTTP_오류와_타임아웃() {
        String body = "{\"results\":{\"common\":{\"totalCount\":\"0\",\"errorCode\":\"-999\",\"errorMessage\":\"시스템에러\"}}}";
        UpstreamResult<JusoSearchData> sys = JusoClient.interpret(
                new dev.moonjong.crmledger.common.upstream.HttpOutcome(200, body.getBytes(), false, null, 1, 1), now);
        assertThat(sys.failure()).isEqualTo(UpstreamFailure.ERROR);
        assertThat(JusoClient.interpret(Fixtures.status(500, null), now).failure()).isEqualTo(UpstreamFailure.ERROR);
        assertThat(JusoClient.interpret(Fixtures.status(429, null), now).failure()).isEqualTo(UpstreamFailure.RATE_LIMITED);
        assertThat(JusoClient.interpret(Fixtures.timeout(), now).failure()).isEqualTo(UpstreamFailure.TIMEOUT);
        assertThat(JusoClient.interpret(
                new dev.moonjong.crmledger.common.upstream.HttpOutcome(200, "<html>".getBytes(), false, null, 1, 1), now)
                .failure()).isEqualTo(UpstreamFailure.ERROR);
    }

    @Test
    void 후보정렬은_지번이_정확히_같은_후보를_먼저() {
        UpstreamResult<JusoSearchData> r = JusoClient.interpret(Fixtures.ok("juso_multiple.json"), now);
        AddressOutcome o = service.interpret("서울특별시 종로구 청운동 1번지", r);
        List<Candidate> cs = o.candidates();
        assertThat(cs).hasSize(2);
        assertThat(cs.get(0).pnu()).isEqualTo("1111010100100010000");
        assertThat(cs.get(1).pnu()).isEqualTo("1126010200100830008");
    }
}
