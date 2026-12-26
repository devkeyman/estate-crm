package dev.moonjong.crmledger.batch;

import dev.moonjong.crmledger.batch.dto.BatchJobDetail;
import dev.moonjong.crmledger.batch.dto.BatchJobView;
import dev.moonjong.crmledger.batch.dto.BatchRequest;
import dev.moonjong.crmledger.common.ApiResponse;
import dev.moonjong.crmledger.common.Envelopes;
import dev.moonjong.crmledger.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "admin")
@Validated
@RestController
@RequestMapping("/api/admin/batches")
public class AdminBatchController {

    private final BatchService service;
    private final Envelopes envelopes;

    public AdminBatchController(BatchService service, Envelopes envelopes) {
        this.service = service;
        this.envelopes = envelopes;
    }

    @Operation(summary = "배치 목록(최신순)")
    @GetMapping
    public ApiResponse<PageResponse<BatchJobView>> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return envelopes.ok(service.list(page, size));
    }

    @Operation(summary = "배치 실행(X-Admin-Token 필요, 202)")
    @PostMapping
    public ResponseEntity<ApiResponse<BatchJobView>> start(
            @Parameter(description = "관리자 토큰") @RequestHeader(value = "X-Admin-Token", required = false) String token,
            @Valid @RequestBody BatchRequest req) {
        return envelopes.status(HttpStatus.ACCEPTED, service.start(req.jobType(), TriggerType.MANUAL));
    }

    @Operation(summary = "배치 상세(항목별 결과)")
    @GetMapping("/{id}")
    public ApiResponse<BatchJobDetail> get(@PathVariable Long id) {
        return envelopes.ok(service.get(id));
    }
}
