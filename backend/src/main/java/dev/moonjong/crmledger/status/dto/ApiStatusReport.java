package dev.moonjong.crmledger.status.dto;

import java.util.List;
import java.util.Map;

public record ApiStatusReport(List<ApiStatusView> latest, List<ApiStatusView> history, Map<String, Long> errorCounts) {
}
