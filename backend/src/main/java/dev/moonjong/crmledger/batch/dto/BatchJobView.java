package dev.moonjong.crmledger.batch.dto;

import dev.moonjong.crmledger.batch.BatchJob;
import dev.moonjong.crmledger.batch.BatchJobType;
import dev.moonjong.crmledger.batch.BatchStatus;
import dev.moonjong.crmledger.batch.TriggerType;
import dev.moonjong.crmledger.common.Times;
import java.time.OffsetDateTime;

/** BatchJob(api-contract.md 5장). */
public record BatchJobView(Long id, BatchJobType jobType, BatchStatus status, TriggerType triggerType,
                           Integer targetCount, Integer successCount, Integer failureCount, String message,
                           OffsetDateTime startedAt, OffsetDateTime finishedAt, OffsetDateTime createdAt) {

    public static BatchJobView of(BatchJob j) {
        return new BatchJobView(j.getId(), j.getJobType(), j.getStatus(), j.getTriggerType(), j.getTargetCount(),
                j.getSuccessCount(), j.getFailureCount(), j.getMessage(), Times.kst(j.getStartedAt()),
                Times.kst(j.getFinishedAt()), Times.kst(j.getCreatedAt()));
    }
}
