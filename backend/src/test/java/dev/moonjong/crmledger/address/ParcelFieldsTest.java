package dev.moonjong.crmledger.address;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.support.Fixtures;
import org.junit.jupiter.api.Test;

class ParcelFieldsTest {

    private static JusoItem first(String fixture) {
        JsonNode n = Fixtures.json(fixture).path("results").path("juso").get(0);
        return JusoItem.from(n);
    }

    @Test
    void 성암로301은_19자리_PNU로_변환된다() {
        ParcelFields p = ParcelFields.from(first("juso_seongam301.json"));
        assertThat(p.admCd()).isEqualTo("1144012700");
        assertThat(p.sigunguCd()).isEqualTo("11440");
        assertThat(p.bjdongCd()).isEqualTo("12700");
        assertThat(p.platGbCd()).isEqualTo("0");
        assertThat(p.bun()).isEqualTo("1595");
        assertThat(p.ji()).isEqualTo("0000");
        // 계획서 11.1 N1의 20자리 값은 오기이고, 4.2 규칙의 결과는 아래 19자리다.
        assertThat(p.pnu()).isEqualTo("1144012700115950000").hasSize(19);
        assertThat(p.validPnu()).isTrue();
    }

    @Test
    void 산번지는_platGbCd_1이고_PNU_11번째_자리가_2다() {
        ParcelFields p = ParcelFields.from(first("juso_mountain.json"));
        assertThat(p.platGbCd()).isEqualTo("1");
        assertThat(p.pnu().charAt(10)).isEqualTo('2');
        assertThat(p.bun()).isEqualTo("0001");
        assertThat(p.ji()).isEqualTo("0012");
        assertThat(p.pnu()).isEqualTo("1111010100200010012");
    }

    @Test
    void 본번_부번은_왼쪽을_0으로_채운다() {
        assertThat(ParcelFields.pad4("12")).isEqualTo("0012");
        assertThat(ParcelFields.pad4("0052")).isEqualTo("0052");
        assertThat(ParcelFields.pad4(null)).isEqualTo("0000");
        assertThat(ParcelFields.pad4("")).isEqualTo("0000");
        assertThat(ParcelFields.pad4(" 8 ")).isEqualTo("0008");
    }

    @Test
    void admCd가_10자리가_아니면_변환하지_않는다() {
        JusoItem bad = new JusoItem(null, null, null, null, "11440", null, null, null, null, null, null, null, null,
                "0", "1", "0", null);
        assertThatThrownBy(() -> ParcelFields.from(bad)).isInstanceOf(IllegalArgumentException.class);
        assertThat(AddressService.toCandidate(bad)).isNull();
    }

    @Test
    void PNU에서_필지키를_만든다() {
        ParcelKey k = ParcelKey.fromPnu("1126010200100830008");
        assertThat(k.sigunguCd()).isEqualTo("11260");
        assertThat(k.bjdongCd()).isEqualTo("10200");
        assertThat(k.platGbCd()).isEqualTo("0");
        assertThat(k.bun()).isEqualTo("0083");
        assertThat(k.ji()).isEqualTo("0008");
        assertThat(k.jibunNumber()).isEqualTo("83-8");
        assertThat(ParcelKey.validPnu("123")).isFalse();
        assertThat(ParcelKey.validPnu("11260102003008300a8")).isFalse();
        assertThat(ParcelKey.validPnu("1126010200300830008")).isFalse();
        assertThat(ParcelKey.of("11440", "12700", "0", "1595", "0").pnu()).isEqualTo("1144012700115950000");
    }
}
