package dev.moonjong.crmledger.address;

/**
 * 필지 식별 값. 건축HUB 요청 파라미터(sigunguCd, bjdongCd, platGbCd, bun, ji)와 VWorld pnu를 함께 담는다.
 * platGbCd는 0 대지 / 1 산 / 2 블록. PNU의 토지구분은 1 일반 / 2 산.
 */
public record ParcelKey(String sigunguCd, String bjdongCd, String platGbCd, String bun, String ji, String pnu) {

    public String admCd() {
        return sigunguCd + bjdongCd;
    }

    public String cacheKey() {
        return sigunguCd + "|" + bjdongCd + "|" + platGbCd + "|" + bun + "|" + ji;
    }

    /** 19자리 숫자 PNU에서 만든다. 형식은 호출 전에 검증한다(11번째 자리는 1 또는 2). */
    public static ParcelKey fromPnu(String pnu) {
        String plat = pnu.charAt(10) == '2' ? "1" : "0";
        return new ParcelKey(pnu.substring(0, 5), pnu.substring(5, 10), plat,
                pnu.substring(11, 15), pnu.substring(15, 19), pnu);
    }

    /** 대지구분 0/1이면 PNU를 만들 수 있다. 2(블록)는 PNU 체계로 옮길 수 없어 null. */
    public static ParcelKey of(String sigunguCd, String bjdongCd, String platGbCd, String bun, String ji) {
        String b = ParcelFields.pad4(bun);
        String j = ParcelFields.pad4(ji);
        String pnu = switch (platGbCd) {
            case "0" -> sigunguCd + bjdongCd + "1" + b + j;
            case "1" -> sigunguCd + bjdongCd + "2" + b + j;
            default -> null;
        };
        return new ParcelKey(sigunguCd, bjdongCd, platGbCd, b, j, pnu);
    }

    public static boolean validPnu(String pnu) {
        return pnu != null && pnu.matches("\\d{19}") && (pnu.charAt(10) == '1' || pnu.charAt(10) == '2');
    }

    /** 사람이 읽는 지번 번호(예: 1595, 83-8, 산1). 보조 대조 경고에 쓴다. */
    public String jibunNumber() {
        int main = Integer.parseInt(bun);
        int sub = Integer.parseInt(ji);
        return ("1".equals(platGbCd) ? "산" : "") + main + (sub > 0 ? "-" + sub : "");
    }

    public String platGbLabel() {
        return platGbLabel(platGbCd);
    }

    public static String platGbLabel(String platGbCd) {
        if (platGbCd == null) {
            return null;
        }
        return switch (platGbCd) {
            case "0" -> "대지";
            case "1" -> "산";
            case "2" -> "블록";
            default -> null;
        };
    }
}
