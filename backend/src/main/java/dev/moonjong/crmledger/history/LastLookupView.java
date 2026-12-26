package dev.moonjong.crmledger.history;

import dev.moonjong.crmledger.common.StatusCode;
import java.time.Instant;

public record LastLookupView(Long propertyId, Long id, StatusCode statusCode, Instant checkedAt) {
}
