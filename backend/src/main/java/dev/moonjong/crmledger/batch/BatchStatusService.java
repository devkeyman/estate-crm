package dev.moonjong.crmledger.batch;

import dev.moonjong.crmledger.common.Strings;
import dev.moonjong.crmledger.property.Property;
import dev.moonjong.crmledger.property.PropertyRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 배치 상태 갱신·항목 저장을 짧은 별도 트랜잭션으로 한다(계획서 7.6). 항목마다 REQUIRES_NEW라 한 건 실패가 전체를 롤백하지 않는다. */
@Service
public class BatchStatusService {

    static final List<BatchStatus> ACTIVE = List.of(BatchStatus.QUEUED, BatchStatus.RUNNING);

    private final BatchJobRepository jobRepository;
    private final BatchJobItemRepository itemRepository;
    private final PropertyRepository propertyRepository;
    private final Clock clock;

    public BatchStatusService(BatchJobRepository jobRepository, BatchJobItemRepository itemRepository,
                              PropertyRepository propertyRepository, Clock clock) {
        this.jobRepository = jobRepository;
        this.itemRepository = itemRepository;
        this.propertyRepository = propertyRepository;
        this.clock = clock;
    }

    public record Target(Long id, String name, String address, String pnu, String roadAddress, String jibunAddress) {
    }

    @Transactional(readOnly = true)
    public boolean hasActive() {
        return jobRepository.existsByStatusIn(ACTIVE);
    }

    /** 대상: 주소 또는 PNU가 있는 매물(주소는 필수 컬럼이라 사실상 전체), id 순. */
    @Transactional(readOnly = true)
    public List<Target> targets() {
        return propertyRepository.findAllByOrderByIdAsc().stream()
                .filter(p -> p.getPnu() != null || (p.getAddress() != null && !p.getAddress().isBlank()))
                .map(BatchStatusService::target)
                .toList();
    }

    private static Target target(Property p) {
        return new Target(p.getId(), p.getName(), p.getAddress(), p.getPnu(), p.getRoadAddress(), p.getJibunAddress());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public BatchJob createQueued(BatchJobType type, TriggerType trigger, int targetCount) {
        BatchJob job = BatchJob.create();
        job.setJobType(type);
        job.setStatus(BatchStatus.QUEUED);
        job.setTriggerType(trigger);
        job.setTargetCount(targetCount);
        job.setSuccessCount(0);
        job.setFailureCount(0);
        job.setCreatedAt(Instant.now(clock));
        return jobRepository.save(job);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markRunning(Long jobId) {
        BatchJob job = jobRepository.findById(jobId).orElseThrow();
        job.setStatus(BatchStatus.RUNNING);
        job.setStartedAt(Instant.now(clock));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, timeout = 5)
    public void saveItem(Long jobId, int seq, Long propertyId, Long historyId, BatchItemStatus status, String message,
                         int elapsedMs) {
        BatchJobItem item = BatchJobItem.create();
        item.setBatchJobId(jobId);
        item.setSeq(seq);
        item.setPropertyId(propertyId);
        item.setLookupHistoryId(historyId);
        item.setStatus(status);
        item.setMessage(Strings.cut(message, 300));
        item.setElapsedMs(elapsedMs);
        itemRepository.save(item);
        BatchJob job = jobRepository.findById(jobId).orElseThrow();
        if (status == BatchItemStatus.SUCCESS) {
            job.setSuccessCount(job.getSuccessCount() + 1);
        } else {
            job.setFailureCount(job.getFailureCount() + 1);
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void finish(Long jobId, BatchStatus status, String message) {
        BatchJob job = jobRepository.findById(jobId).orElseThrow();
        job.setStatus(status);
        job.setMessage(Strings.cut(message, 500));
        job.setFinishedAt(Instant.now(clock));
    }

    /** 서버가 배치 도중 재시작되면 QUEUED/RUNNING이 남아 다음 실행을 막는다. 기동 시 FAILED로 정리한다. */
    @Transactional
    public int failStale() {
        List<BatchJob> stale = jobRepository.findByStatusIn(ACTIVE);
        Instant now = Instant.now(clock);
        for (BatchJob job : stale) {
            job.setStatus(BatchStatus.FAILED);
            job.setMessage("서버 재시작으로 중단된 배치입니다.");
            job.setFinishedAt(now);
        }
        return stale.size();
    }
}
