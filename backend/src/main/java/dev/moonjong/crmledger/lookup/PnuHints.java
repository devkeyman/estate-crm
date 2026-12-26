package dev.moonjong.crmledger.lookup;

/** 후보를 골라 PNU로 조회할 때 넘어오는 주소 문자열(계획서 7.2). */
public record PnuHints(String jibun, String road, String buildingName) {

    public static final PnuHints NONE = new PnuHints(null, null, null);
}
