package dev.moonjong.crmledger.status.dto;

import dev.moonjong.crmledger.status.ApiHealth;
import java.time.OffsetDateTime;

/** ApiStatus(api-contract.md 5장). 점검 기록이 없으면 UNKNOWN, 나머지 null. */
public record ApiStatusView(String service, ApiHealth status, Integer latencyMs, String resultCode, String message,
                            OffsetDateTime checkedAt) {
}
