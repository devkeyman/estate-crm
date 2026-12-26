package dev.moonjong.crmledger.address;

import dev.moonjong.crmledger.lookup.InputRules;
import dev.moonjong.crmledger.lookup.LookupService;
import dev.moonjong.crmledger.lookup.dto.AddressSearchResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "address")
@Validated
@RestController
@RequestMapping("/api/address")
public class AddressController {

    private final LookupService service;

    public AddressController(LookupService service) {
        this.service = service;
    }

    @Operation(summary = "주소 후보 검색", description = "결과 1건 이상이면 OK + 후보 목록, 0건이면 NOT_FOUND(404)")
    @GetMapping("/search")
    public ResponseEntity<AddressSearchResponse> search(
            @Parameter(example = "서울특별시 마포구 성암로 301") @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int count,
            @RequestParam(required = false) String source) {
        LookupService.Outcome<AddressSearchResponse> out =
                service.searchAddress(InputRules.query(q), count, InputRules.source(source));
        return ResponseEntity.status(out.httpStatus()).body(out.body());
    }
}
