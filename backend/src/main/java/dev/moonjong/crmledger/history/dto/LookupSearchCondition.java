package dev.moonjong.crmledger.history.dto;

import dev.moonjong.crmledger.common.StatusCode;
import dev.moonjong.crmledger.history.LookupSource;
import java.time.LocalDate;

/** 수집 이력 검색 조건. from/to는 Asia/Seoul 날짜(to 포함). */
public record LookupSearchCondition(StatusCode status, LookupSource source, LocalDate from, LocalDate to, String q) {
}
