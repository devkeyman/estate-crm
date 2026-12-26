package dev.moonjong.crmledger.landuse;

import dev.moonjong.crmledger.lookup.InputRules;
import dev.moonjong.crmledger.lookup.LookupService;
import dev.moonjong.crmledger.lookup.dto.LandUseLookupResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "land-use")
@RestController
@RequestMapping("/api/land-use")
public class LandUseController {

    private final LookupService service;

    public LandUseController(LookupService service) {
        this.service = service;
    }

    @Operation(summary = "토지이용계획만 조회")
    @GetMapping
    public ResponseEntity<LandUseLookupResponse> landUse(
            @Parameter(example = "1126010200100830008") @RequestParam(required = false) String pnu,
            @RequestParam(required = false) String source) {
        LookupService.Outcome<LandUseLookupResponse> out =
                service.landUse(InputRules.pnu(pnu), InputRules.source(source));
        return ResponseEntity.status(out.httpStatus()).body(out.body());
    }
}
