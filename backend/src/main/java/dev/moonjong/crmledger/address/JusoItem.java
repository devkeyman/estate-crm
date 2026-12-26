package dev.moonjong.crmledger.address;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.common.upstream.JsonBodies;

/** 도로명주소 검색 결과 juso[] 원소(계획서 4.2). raw는 원소 원문. */
public record JusoItem(
        String roadAddr, String roadAddrPart1, String jibunAddr, String zipNo, String admCd,
        String rnMgtSn, String bdMgtSn, String bdNm, String bdKdcd,
        String siNm, String sggNm, String emdNm, String liNm,
        String mtYn, String lnbrMnnm, String lnbrSlno,
        JsonNode raw) {

    public static JusoItem from(JsonNode n) {
        return new JusoItem(
                JsonBodies.text(n, "roadAddr"), JsonBodies.text(n, "roadAddrPart1"), JsonBodies.text(n, "jibunAddr"),
                JsonBodies.text(n, "zipNo"), JsonBodies.text(n, "admCd"),
                JsonBodies.text(n, "rnMgtSn"), JsonBodies.text(n, "bdMgtSn"), JsonBodies.text(n, "bdNm"),
                JsonBodies.text(n, "bdKdcd"),
                JsonBodies.text(n, "siNm"), JsonBodies.text(n, "sggNm"), JsonBodies.text(n, "emdNm"),
                JsonBodies.text(n, "liNm"),
                JsonBodies.text(n, "mtYn"), JsonBodies.text(n, "lnbrMnnm"), JsonBodies.text(n, "lnbrSlno"),
                n);
    }
}
