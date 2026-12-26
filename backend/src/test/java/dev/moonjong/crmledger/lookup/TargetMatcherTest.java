package dev.moonjong.crmledger.lookup;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.moonjong.crmledger.address.ParcelKey;
import java.util.List;
import org.junit.jupiter.api.Test;

class TargetMatcherTest {

    private static final ObjectMapper M = new ObjectMapper();
    private static final ParcelKey REQ = ParcelKey.fromPnu("1126010200100830008");

    private static JsonNode item(String sigungu, String bjdong, String plat, String bun, String ji) throws Exception {
        return M.readTree("{\"sigunguCd\":\"" + sigungu + "\",\"bjdongCd\":\"" + bjdong + "\",\"platGbCd\":\"" + plat
                + "\",\"bun\":\"" + bun + "\",\"ji\":\"" + ji + "\",\"platPlc\":\"서울특별시 중랑구 상봉동 83-8번지\"}");
    }

    @Test
    void 코드가_모두_같으면_일치_bun_ji는_0채움_비교() throws Exception {
        assertThat(TargetMatcher.buildingItemMatches(item("11260", "10200", "0", "0083", "0008"), REQ)).isTrue();
        assertThat(TargetMatcher.buildingItemMatches(item("11260", "10200", "0", "83", "8"), REQ)).isTrue();
    }

    @Test
    void 하나라도_다르면_불일치() throws Exception {
        assertThat(TargetMatcher.buildingItemMatches(item("11261", "10200", "0", "0083", "0008"), REQ)).isFalse();
        assertThat(TargetMatcher.buildingItemMatches(item("11260", "10201", "0", "0083", "0008"), REQ)).isFalse();
        assertThat(TargetMatcher.buildingItemMatches(item("11260", "10200", "1", "0083", "0008"), REQ)).isFalse();
        assertThat(TargetMatcher.buildingItemMatches(item("11260", "10200", "0", "0084", "0008"), REQ)).isFalse();
        assertThat(TargetMatcher.buildingItemMatches(item("11260", "10200", "0", "0083", "0009"), REQ)).isFalse();
        assertThat(TargetMatcher.buildingItemMatches(M.readTree("{}"), REQ)).isFalse();
    }

    @Test
    void 전부_불일치와_일부_불일치() throws Exception {
        TargetMatcher.Split all = TargetMatcher.splitBuilding(
                List.of(item("11260", "10200", "0", "0084", "0000"), item("11260", "10200", "0", "0085", "0000")), REQ);
        assertThat(all.matched()).isEmpty();
        assertThat(all.excluded()).isEqualTo(2);
        TargetMatcher.Split part = TargetMatcher.splitBuilding(
                List.of(item("11260", "10200", "0", "0083", "0008"), item("11260", "10200", "0", "0085", "0000")), REQ);
        assertThat(part.matched()).hasSize(1);
        assertThat(part.excluded()).isEqualTo(1);
    }

    @Test
    void 토지이용계획_pnu_대조와_보조경고() throws Exception {
        JsonNode same = M.readTree("{\"pnu\":\"1126010200100830008\",\"mnnmSlno\":\"83-8\"}");
        JsonNode other = M.readTree("{\"pnu\":\"1126010200100830009\",\"mnnmSlno\":\"83-9\"}");
        assertThat(TargetMatcher.landUseMismatch(List.of(same), REQ.pnu())).isFalse();
        assertThat(TargetMatcher.landUseMismatch(List.of(same, other), REQ.pnu())).isTrue();
        assertThat(TargetMatcher.landUseAuxWarnings(List.of(same), REQ)).isEmpty();
        assertThat(TargetMatcher.landUseAuxWarnings(List.of(other), REQ)).hasSize(1);
        assertThat(TargetMatcher.buildingAuxWarnings(List.of(item("11260", "10200", "0", "0083", "0008")), REQ)).isEmpty();
    }
}
