package dev.moonjong.crmledger.address;

/**
 * 주소 검색 결과 → 법정동코드·지번·PNU 변환(계획서 4.2 규칙 그대로).
 * PNU = 법정동코드 10자리 + 토지구분 1자리(1 일반, 2 산) + 본번 4자리 + 부번 4자리 = 19자리.
 */
public record ParcelFields(
        String admCd, String sigunguCd, String bjdongCd,
        String platGbCd, String bun, String ji, String pnu) {

    public static ParcelFields from(JusoItem juso) {
        String admCd = juso.admCd() == null ? "" : juso.admCd().trim();
        if (!admCd.matches("\\d{10}")) {
            throw new IllegalArgumentException("admCd가 10자리 숫자가 아닙니다");
        }
        String bun = pad4(juso.lnbrMnnm());             // 예: 1595 -> "1595", 12 -> "0012"
        String ji = pad4(juso.lnbrSlno());              // 부번 없으면 "0000"
        boolean isMountain = "1".equals(juso.mtYn());
        String platGbCd = isMountain ? "1" : "0";        // 1 산, 0 대지
        String pnu = admCd + (isMountain ? "2" : "1") + bun + ji;   // 19자리
        return new ParcelFields(admCd, admCd.substring(0, 5), admCd.substring(5, 10),
                platGbCd, bun, ji, pnu);
    }

    public boolean validPnu() {
        return pnu != null && pnu.length() == 19 && pnu.chars().allMatch(Character::isDigit);
    }

    public ParcelKey toKey() {
        return new ParcelKey(sigunguCd, bjdongCd, platGbCd, bun, ji, pnu);
    }

    /** 왼쪽을 0으로 채운 4자리(zfill). 숫자 외 문자는 버린다. 4자리를 넘으면 그대로 둔다(PNU 검증에서 걸러진다). */
    public static String pad4(String v) {
        String digits = (v == null) ? "0" : v.replaceAll("\\D", "");
        if (digits.isEmpty()) {
            digits = "0";
        }
        StringBuilder sb = new StringBuilder(digits);
        while (sb.length() < 4) {
            sb.insert(0, '0');
        }
        return sb.toString();
    }
}
