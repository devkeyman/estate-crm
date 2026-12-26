package dev.moonjong.crmledger.lookup;

import dev.moonjong.crmledger.common.ApiException;
import dev.moonjong.crmledger.common.Strings;
import dev.moonjong.crmledger.history.LookupSource;
import dev.moonjong.crmledger.lookup.dto.LookupResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 컨트롤러에는 @Transactional을 붙이지 않는다(계획서 7.6). */
@Tag(name = "lookup")
@RestController
@RequestMapping("/api/lookup")
public class LookupController {

    private final LookupService service;

    public LookupController(LookupService service) {
        this.service = service;
    }

    @Operation(summary = "전체 조회(주소 또는 PNU → 건축물대장 + 토지이용계획)",
            description = "q 또는 pnu 중 하나는 필수. 후보를 골라 조회할 때는 pnu와 jibun·road·building_name을 함께 넘긴다.")
    @GetMapping
    public ResponseEntity<LookupResponse> lookup(
            @Parameter(example = "서울특별시 마포구 성암로 301") @RequestParam(required = false) String q,
            @Parameter(example = "1126010200100830008") @RequestParam(required = false) String pnu,
            @RequestParam(required = false) String jibun,
            @RequestParam(required = false) String road,
            @RequestParam(name = "building_name", required = false) String buildingName,
            @Parameter(hidden = true) @RequestParam(name = "buildingName", required = false) String buildingNameAlias,
            @RequestParam(required = false) Long propertyId,
            @Parameter(description = "FRONT(기본) 또는 ADMIN") @RequestParam(required = false) String source) {
        LookupSource src = InputRules.source(source);
        LookupService.Outcome<LookupResponse> out;
        if (Strings.blankToNull(pnu) != null) {
            String bn = Strings.blankToNull(buildingName) != null ? buildingName : buildingNameAlias;
            out = service.lookupByPnu(InputRules.pnu(pnu), new PnuHints(jibun, road, bn), src, propertyId);
        } else if (q != null) {
            out = service.lookupByAddress(InputRules.query(q), src, propertyId);
        } else {
            throw new ApiException.InvalidInputException("q(주소) 또는 pnu를 입력해 주세요.");
        }
        return ResponseEntity.status(out.httpStatus()).body(out.body());
    }
}
