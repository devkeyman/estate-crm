package dev.moonjong.crmledger.common;

public final class Strings {

    private Strings() {
    }

    /** DB 컬럼 길이에 맞춰 자른다. */
    public static String cut(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    public static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
