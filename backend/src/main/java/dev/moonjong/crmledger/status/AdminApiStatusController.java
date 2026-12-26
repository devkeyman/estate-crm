package dev.moonjong.crmledger.status;

import dev.moonjong.crmledger.common.ApiResponse;
import dev.moonjong.crmledger.common.Envelopes;
import dev.moonjong.crmledger.status.dto.ApiStatusReport;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "admin")
@Validated
@RestController
@RequestMapping("/api/admin/api-status")
public class AdminApiStatusController {

    private final ApiStatusService service;
    private final Envelopes envelopes;

    public AdminApiStatusController(ApiStatusService service, Envelopes envelopes) {
        this.service = service;
        this.envelopes = envelopes;
    }

    @Operation(summary = "API 상태 최신·이력")
    @GetMapping
    public ApiResponse<ApiStatusReport> status(@RequestParam(defaultValue = "24") @Min(1) @Max(720) int hours) {
        return envelopes.ok(service.report(hours));
    }

    @Operation(summary = "API 상태 즉시 점검(X-Admin-Token 필요)")
    @PostMapping("/probe")
    public ApiResponse<ApiStatusReport> probe(
            @Parameter(description = "관리자 토큰") @RequestHeader(value = "X-Admin-Token", required = false) String token,
            @RequestParam(defaultValue = "24") @Min(1) @Max(720) int hours) {
        return envelopes.ok(service.probe(hours));
    }
}
