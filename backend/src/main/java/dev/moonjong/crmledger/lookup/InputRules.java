package dev.moonjong.crmledger.lookup;

import dev.moonjong.crmledger.address.ParcelKey;
import dev.moonjong.crmledger.common.ApiException;
import dev.moonjong.crmledger.common.Strings;
import dev.moonjong.crmledger.history.LookupSource;

/** 조회 계열 입력 검증(계획서 6.1, 7.7). q는 strip 후 2~200자, PNU는 19자리 숫자(11번째 자리 1 또는 2). */
public final class InputRules {

    private InputRules() {
    }

    public static String query(String q) {
        String v = q == null ? "" : q.strip();
        if (v.isEmpty()) {
            throw new ApiException.InvalidInputException("검색어를 입력해 주세요.");
        }
        if (v.length() < 2) {
            throw new ApiException.InvalidInputException("검색어가 너무 짧습니다. 시·도·시군구·도로명까지 입력해 주세요");
        }
        if (v.length() > 200) {
            throw new ApiException.InvalidInputException("검색어는 200자 이하로 입력해 주세요.");
        }
        return v;
    }

    public static String pnu(String pnu) {
        String v = pnu == null ? "" : pnu.strip();
        if (!ParcelKey.validPnu(v)) {
            throw new ApiException.InvalidInputException("PNU는 19자리 숫자여야 합니다(11번째 자리는 1 일반 또는 2 산).");
        }
        return v;
    }

    /** HTTP에서는 FRONT(기본)와 ADMIN만 받는다. BATCH는 내부 전용. */
    public static LookupSource source(String source) {
        String v = Strings.blankToNull(source);
        if (v == null) {
            return LookupSource.FRONT;
        }
        return switch (v.toUpperCase()) {
            case "FRONT" -> LookupSource.FRONT;
            case "ADMIN" -> LookupSource.ADMIN;
            default -> throw new ApiException.InvalidInputException("source는 FRONT 또는 ADMIN이어야 합니다.");
        };
    }
}
