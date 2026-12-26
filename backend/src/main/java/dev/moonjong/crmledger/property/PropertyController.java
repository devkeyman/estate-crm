package dev.moonjong.crmledger.property;

import dev.moonjong.crmledger.common.ApiResponse;
import dev.moonjong.crmledger.common.Envelopes;
import dev.moonjong.crmledger.common.PageResponse;
import dev.moonjong.crmledger.property.dto.PropertyDetail;
import dev.moonjong.crmledger.property.dto.PropertyRequest;
import dev.moonjong.crmledger.property.dto.PropertyView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "property")
@Validated
@RestController
@RequestMapping("/api/properties")
public class PropertyController {

    private final PropertyService service;
    private final Envelopes envelopes;

    public PropertyController(PropertyService service, Envelopes envelopes) {
        this.service = service;
        this.envelopes = envelopes;
    }

    @Operation(summary = "매물 목록", description = "keyword는 매물명·주소 부분 일치")
    @GetMapping
    public ApiResponse<PageResponse<PropertyView>> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) String keyword) {
        return envelopes.ok(service.list(keyword, page, size));
    }

    @Operation(summary = "매물 등록")
    @PostMapping
    public ResponseEntity<ApiResponse<PropertyView>> create(@Valid @RequestBody PropertyRequest req) {
        return envelopes.status(HttpStatus.CREATED, service.create(req));
    }

    @Operation(summary = "매물 상세 + 최근 조회 10건")
    @GetMapping("/{id}")
    public ApiResponse<PropertyDetail> get(@PathVariable Long id) {
        return envelopes.ok(service.get(id));
    }

    @Operation(summary = "매물 수정")
    @PutMapping("/{id}")
    public ApiResponse<PropertyView> update(@PathVariable Long id, @Valid @RequestBody PropertyRequest req) {
        return envelopes.ok(service.update(id, req));
    }

    @Operation(summary = "매물 삭제")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
