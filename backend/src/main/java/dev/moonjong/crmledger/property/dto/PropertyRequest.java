package dev.moonjong.crmledger.property.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 매물 등록·수정 body(JSON은 snake_case: dong_ho). */
public record PropertyRequest(
        @Schema(example = "상암 사옥") @NotBlank @Size(max = 200) String name,
        @Schema(example = "서울특별시 마포구 성암로 301") @NotBlank @Size(max = 300) String address,
        @Size(max = 50) String dongHo,
        @Size(max = 5000) String memo) {
}
