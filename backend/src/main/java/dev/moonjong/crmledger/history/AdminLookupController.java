package dev.moonjong.crmledger.history;

import dev.moonjong.crmledger.common.ApiException;
import dev.moonjong.crmledger.common.ApiResponse;
import dev.moonjong.crmledger.common.Envelopes;
import dev.moonjong.crmledger.common.PageResponse;
import dev.moonjong.crmledger.common.StatusCode;
import dev.moonjong.crmledger.common.Strings;
import dev.moonjong.crmledger.history.dto.AdminSummary;
import dev.moonjong.crmledger.history.dto.LookupDetail;
import dev.moonjong.crmledger.history.dto.LookupRow;
import dev.moonjong.crmledger.history.dto.LookupSearchCondition;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "admin")
@Validated
@RestController
@RequestMapping("/api/admin")
public class AdminLookupController {

    private final HistoryService service;
    private final Envelopes envelopes;

    public AdminLookupController(HistoryService service, Envelopes envelopes) {
        this.service = service;
        this.envelopes = envelopes;
    }

    @Operation(summary = "수집 이력 목록", description = "from/to는 YYYY-MM-DD(Asia/Seoul, to 포함). q는 검색어·주소·PNU·request_id 부분 일치")
    @GetMapping("/lookups")
    public ApiResponse<PageResponse<LookupRow>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        LookupSearchCondition c = new LookupSearchCondition(
                parseEnum(StatusCode.class, status, "status"),
                parseEnum(LookupSource.class, source, "source"),
                parseDate(from, "from"), parseDate(to, "to"), Strings.blankToNull(q));
        return envelopes.ok(service.search(c, page, size));
    }

    @Operation(summary = "수집 이력 상세(후보·스냅샷·호출 로그·원문)")
    @GetMapping("/lookups/{id}")
    public ApiResponse<LookupDetail> detail(@PathVariable Long id) {
        return envelopes.ok(service.detail(id));
    }

    @Operation(summary = "대시보드 요약")
    @GetMapping("/summary")
    public ApiResponse<AdminSummary> summary() {
        return envelopes.ok(service.summary());
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String value, String name) {
        String v = Strings.blankToNull(value);
        if (v == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, v.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ApiException.InvalidInputException(name + " 값이 올바르지 않습니다: " + v);
        }
    }

    private static LocalDate parseDate(String value, String name) {
        String v = Strings.blankToNull(value);
        if (v == null) {
            return null;
        }
        try {
            return LocalDate.parse(v);
        } catch (DateTimeParseException e) {
            throw new ApiException.InvalidInputException(name + "는 YYYY-MM-DD 형식이어야 합니다.");
        }
    }
}
