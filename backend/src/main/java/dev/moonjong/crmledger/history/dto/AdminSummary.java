package dev.moonjong.crmledger.history.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import dev.moonjong.crmledger.batch.dto.BatchJobView;
import dev.moonjong.crmledger.status.dto.ApiStatusView;
import java.util.List;
import java.util.Map;

/** 대시보드(/api/admin/summary, api-contract.md 5장). */
public record AdminSummary(
        long todayCount,
        Map<String, Long> statusCounts,
        @JsonProperty("failures_24h") long failures24h,
        BatchJobView latestBatch,
        List<ApiStatusView> apiStatus,
        List<LookupRow> recent,
        List<LookupRow> recentFailures) {
}
