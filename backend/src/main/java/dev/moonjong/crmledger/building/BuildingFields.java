package dev.moonjong.crmledger.building;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.common.upstream.JsonBodies;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * 건축물대장 필드 값 변환. 빈 문자열·결측은 null, 0은 0으로 둔다(계획서 4.3 #6: 0과 결측 구분, 추정·보간 금지).
 */
final class BuildingFields {

    private static final DateTimeFormatter BASIC = DateTimeFormatter.BASIC_ISO_DATE;

    private BuildingFields() {
    }

    static String str(JsonNode n, String f) {
        String v = JsonBodies.text(n, f);
        return v == null || v.isEmpty() ? null : v;
    }

    static BigDecimal decimal(JsonNode n, String f) {
        String v = JsonBodies.text(n, f);
        if (v == null || v.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(v);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static Integer integer(JsonNode n, String f) {
        BigDecimal d = decimal(n, f);
        if (d == null) {
            return null;
        }
        try {
            return d.intValueExact();
        } catch (ArithmeticException e) {
            return d.intValue();
        }
    }

    /** YYYYMMDD → LocalDate. 형식이 틀리거나 존재하지 않는 날짜(예: 20150000)는 null. */
    static LocalDate date(JsonNode n, String f) {
        String v = JsonBodies.text(n, f);
        if (v == null || !v.matches("\\d{8}")) {
            return null;
        }
        try {
            return LocalDate.parse(v, BASIC);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    static String isoDate(JsonNode n, String f) {
        LocalDate d = date(n, f);
        return d == null ? null : d.toString();
    }

    /** rserthqkDsgnApplyYn: 1 적용 / 0 미적용. */
    static String seismic(JsonNode n) {
        String v = str(n, "rserthqkDsgnApplyYn");
        if (v == null) {
            return null;
        }
        return switch (v) {
            case "1", "Y" -> "적용";
            case "0", "N" -> "미적용";
            default -> v;
        };
    }
}
