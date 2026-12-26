package dev.moonjong.crmledger.lookup;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.address.ParcelFields;
import dev.moonjong.crmledger.address.ParcelKey;
import dev.moonjong.crmledger.common.upstream.JsonBodies;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 대상 대조(계획서 6.4(3)). 부수 효과 없는 순수 함수만 둔다.
 * 1차 기준은 코드 비교이고, 대지위치·법정동·지번 문자열 비교는 경고만 남긴다.
 */
public final class TargetMatcher {

    private TargetMatcher() {
    }

    public record Split(List<JsonNode> matched, int excluded) {
    }

    /** 건축물대장 item: sigunguCd, bjdongCd, platGbCd, zfill(bun,4), zfill(ji,4)가 요청과 모두 같아야 일치. */
    public static boolean buildingItemMatches(JsonNode item, ParcelKey req) {
        return eq(JsonBodies.text(item, "sigunguCd"), req.sigunguCd())
                && eq(JsonBodies.text(item, "bjdongCd"), req.bjdongCd())
                && eq(JsonBodies.text(item, "platGbCd"), req.platGbCd())
                && padEq(JsonBodies.text(item, "bun"), req.bun())
                && padEq(JsonBodies.text(item, "ji"), req.ji());
    }

    public static Split splitBuilding(List<JsonNode> items, ParcelKey req) {
        List<JsonNode> matched = new ArrayList<>();
        int excluded = 0;
        for (JsonNode item : items) {
            if (buildingItemMatches(item, req)) {
                matched.add(item);
            } else {
                excluded++;
            }
        }
        return new Split(matched, excluded);
    }

    /** 토지이용계획: pnu가 있는 item 중 하나라도 요청 pnu와 다르면 불일치. */
    public static boolean landUseMismatch(List<JsonNode> items, String requestedPnu) {
        for (JsonNode item : items) {
            String pnu = JsonBodies.text(item, "pnu");
            if (pnu != null && !pnu.isEmpty() && !pnu.equals(requestedPnu)) {
                return true;
            }
        }
        return false;
    }

    /** 보조 확인: platPlc에 요청 지번 번호가 없으면 경고. */
    public static List<String> buildingAuxWarnings(List<JsonNode> matched, ParcelKey req) {
        List<String> warnings = new ArrayList<>();
        String number = req.jibunNumber();
        Pattern p = Pattern.compile("(^|[^0-9-])" + Pattern.quote(number) + "($|[^0-9-])");
        for (JsonNode item : matched) {
            String platPlc = JsonBodies.text(item, "platPlc");
            if (platPlc != null && !platPlc.isEmpty() && !p.matcher(platPlc.replace("산 ", "산")).find()) {
                warnings.add("대지위치(" + platPlc + ")가 요청 지번(" + number + ")과 달라 보입니다. 코드 기준으로는 일치합니다.");
                break;
            }
        }
        return warnings;
    }

    /** 보조 확인: mnnmSlno가 요청 지번 번호와 다르면 경고. */
    public static List<String> landUseAuxWarnings(List<JsonNode> items, ParcelKey req) {
        List<String> warnings = new ArrayList<>();
        String number = req.jibunNumber().replace("산", "");
        for (JsonNode item : items) {
            String m = JsonBodies.text(item, "mnnmSlno");
            if (m != null && !m.isEmpty() && !m.replaceAll("[\\s산]", "").equals(number)) {
                warnings.add("토지이용계획 응답 지번(" + m + ")이 요청 지번(" + req.jibunNumber() + ")과 달라 보입니다.");
                break;
            }
        }
        return warnings;
    }

    private static boolean eq(String actual, String expected) {
        return actual != null && actual.equals(expected);
    }

    private static boolean padEq(String actual, String expected) {
        return actual != null && !actual.isEmpty() && ParcelFields.pad4(actual).equals(expected);
    }
}
