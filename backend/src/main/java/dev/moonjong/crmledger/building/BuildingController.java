package dev.moonjong.crmledger.building;

import dev.moonjong.crmledger.address.ParcelKey;
import dev.moonjong.crmledger.common.ApiException;
import dev.moonjong.crmledger.common.Strings;
import dev.moonjong.crmledger.lookup.InputRules;
import dev.moonjong.crmledger.lookup.LookupService;
import dev.moonjong.crmledger.lookup.dto.BuildingLookupResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "building")
@RestController
@RequestMapping("/api/building")
public class BuildingController {

    private final LookupService service;

    public BuildingController(LookupService service) {
        this.service = service;
    }

    @Operation(summary = "건축물대장만 조회", description = "pnu 또는 sigunguCd·bjdongCd·platGbCd·bun·ji")
    @GetMapping
    public ResponseEntity<BuildingLookupResponse> building(
            @Parameter(example = "1144012700115950000") @RequestParam(required = false) String pnu,
            @RequestParam(required = false) String sigunguCd,
            @RequestParam(required = false) String bjdongCd,
            @RequestParam(required = false) String platGbCd,
            @RequestParam(required = false) String bun,
            @RequestParam(required = false) String ji,
            @RequestParam(required = false) String source) {
        ParcelKey parcel;
        if (Strings.blankToNull(pnu) != null) {
            parcel = ParcelKey.fromPnu(InputRules.pnu(pnu));
        } else {
            if (sigunguCd == null || !sigunguCd.matches("\\d{5}") || bjdongCd == null || !bjdongCd.matches("\\d{5}")
                    || bun == null || !bun.matches("\\d{1,4}") || (ji != null && !ji.isBlank() && !ji.matches("\\d{1,4}"))
                    || (platGbCd != null && !platGbCd.isBlank() && !platGbCd.matches("[012]"))) {
                throw new ApiException.InvalidInputException(
                        "pnu(19자리) 또는 sigunguCd(5자리)·bjdongCd(5자리)·bun(1~4자리)·ji·platGbCd(0/1/2)를 입력해 주세요.");
            }
            parcel = ParcelKey.of(sigunguCd, bjdongCd, platGbCd == null || platGbCd.isBlank() ? "0" : platGbCd,
                    bun, ji);
        }
        LookupService.Outcome<BuildingLookupResponse> out = service.building(parcel, InputRules.source(source));
        return ResponseEntity.status(out.httpStatus()).body(out.body());
    }
}
