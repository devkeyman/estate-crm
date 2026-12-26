package dev.moonjong.crmledger.batch.dto;

import dev.moonjong.crmledger.batch.BatchJobType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** body {"job_type":"PROPERTY_REVERIFY"} */
public record BatchRequest(@Schema(example = "PROPERTY_REVERIFY") @NotNull BatchJobType jobType) {
}
