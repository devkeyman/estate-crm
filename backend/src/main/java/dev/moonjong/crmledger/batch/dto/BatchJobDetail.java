package dev.moonjong.crmledger.batch.dto;

import dev.moonjong.crmledger.batch.BatchItemStatus;
import dev.moonjong.crmledger.batch.BatchJobType;
import dev.moonjong.crmledger.batch.BatchStatus;
import dev.moonjong.crmledger.batch.TriggerType;
import java.time.OffsetDateTime;
import java.util.List;

/** BatchJob + items(api-contract.md 5장). */
public record BatchJobDetail(Long id, BatchJobType jobType, BatchStatus status, TriggerType triggerType,
                             Integer targetCount, Integer successCount, Integer failureCount, String message,
                             OffsetDateTime startedAt, OffsetDateTime finishedAt, OffsetDateTime createdAt,
                             List<Item> items) {

    public record Item(Integer seq, Long propertyId, String propertyName, Long lookupHistoryId,
                       BatchItemStatus status, String message, Integer elapsedMs) {
    }

    public static BatchJobDetail of(BatchJobView v, List<Item> items) {
        return new BatchJobDetail(v.id(), v.jobType(), v.status(), v.triggerType(), v.targetCount(), v.successCount(),
                v.failureCount(), v.message(), v.startedAt(), v.finishedAt(), v.createdAt(), items);
    }
}
