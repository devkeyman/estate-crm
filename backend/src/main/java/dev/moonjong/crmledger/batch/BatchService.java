package dev.moonjong.crmledger.batch;

import dev.moonjong.crmledger.address.ParcelKey;
import dev.moonjong.crmledger.batch.dto.BatchJobDetail;
import dev.moonjong.crmledger.batch.dto.BatchJobView;
import dev.moonjong.crmledger.common.ApiException;
import dev.moonjong.crmledger.common.PageResponse;
import dev.moonjong.crmledger.common.RequestIds;
import dev.moonjong.crmledger.common.StatusCode;
import dev.moonjong.crmledger.history.LookupSource;
import dev.moonjong.crmledger.lookup.LookupService;
import dev.moonjong.crmledger.lookup.PnuHints;
import dev.moonjong.crmledger.lookup.dto.LookupResponse;
import dev.moonjong.crmledger.property.Property;
import dev.moonjong.crmledger.property.PropertyRepository;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 매물 재검증 배치 PROPERTY_REVERIFY(계획서 6.7, 7.9). 동시에 1개만 실행(AtomicBoolean + batch_job 상태 확인).
 * Phase 1은 이력만 쌓는다. Phase 2: 직전 스냅샷과 비교하는 변경 감지를 여기에 붙인다.
 */
@Service
public class BatchService {

    private static final Logger log = LoggerFactory.getLogger(BatchService.class);

    private final BatchStatusService statusService;
    private final BatchJobRepository jobRepository;
    private final BatchJobItemRepository itemRepository;
    private final PropertyRepository propertyRepository;
    private final LookupService lookupService;
    private final ExecutorService executor;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public BatchService(BatchStatusService statusService, BatchJobRepository jobRepository,
                        BatchJobItemRepository itemRepository, PropertyRepository propertyRepository,
                        LookupService lookupService, @Qualifier("virtualExecutor") ExecutorService executor) {
        this.statusService = statusService;
        this.jobRepository = jobRepository;
        this.itemRepository = itemRepository;
        this.propertyRepository = propertyRepository;
        this.lookupService = lookupService;
        this.executor = executor;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void cleanUpStaleJobs() {
        try {
            int n = statusService.failStale();
            if (n > 0) {
                log.warn("batch_stale_cleanup count={}", n);
            }
        } catch (Exception e) {
            log.warn("batch_stale_cleanup_failed error={}", e.toString());
        }
    }

    /** 배치 작업을 QUEUED로 만들고 비동기로 실행한다. 이미 실행 중이면 INVALID_INPUT(api-contract.md 5장). */
    public BatchJobView start(BatchJobType type, TriggerType trigger) {
        if (!running.compareAndSet(false, true)) {
            throw new ApiException.InvalidInputException("이미 실행 중인 배치가 있습니다");
        }
        try {
            if (statusService.hasActive()) {
                throw new ApiException.InvalidInputException("이미 실행 중인 배치가 있습니다");
            }
            List<BatchStatusService.Target> targets = statusService.targets();
            BatchJob job = statusService.createQueued(type, trigger, targets.size());
            BatchJobView view = BatchJobView.of(job);
            executor.submit(() -> run(job.getId(), targets));
            return view;
        } catch (RuntimeException e) {
            running.set(false);
            throw e;
        }
    }

    public boolean isRunning() {
        return running.get();
    }

    void run(Long jobId, List<BatchStatusService.Target> targets) {
        int success = 0;
        int failure = 0;
        int skipped = 0;
        try {
            statusService.markRunning(jobId);
            int seq = 1;
            for (BatchStatusService.Target t : targets) {
                String requestId = RequestIds.newId();
                MDC.put(RequestIds.MDC_KEY, requestId);
                long started = System.nanoTime();
                BatchItemStatus status;
                String message;
                Long historyId = null;
                try {
                    LookupService.Outcome<LookupResponse> out = ParcelKey.validPnu(t.pnu())
                            ? lookupService.lookupByPnu(t.pnu(), new PnuHints(t.jibunAddress(), t.roadAddress(), null),
                            LookupSource.BATCH, t.id())
                            : lookupService.lookupByAddress(t.address(), LookupSource.BATCH, t.id());
                    historyId = out.historyId();
                    StatusCode code = out.body().status().code();
                    if (LookupService.answered(code)) {
                        status = BatchItemStatus.SUCCESS;
                    } else if (code == StatusCode.NEED_SELECTION) {
                        status = BatchItemStatus.SKIPPED;
                    } else {
                        status = BatchItemStatus.FAILED;
                    }
                    message = code.name() + ": " + out.body().status().message();
                } catch (ApiException.NotFoundException e) {
                    status = BatchItemStatus.SKIPPED;
                    message = "매물이 삭제되어 건너뛰었습니다.";
                } catch (Exception e) {
                    log.error("batch_item_error jobId={} propertyId={}", jobId, t.id(), e);
                    status = BatchItemStatus.FAILED;
                    message = "INTERNAL_ERROR: 처리 중 오류가 발생했습니다.";
                }
                int ms = (int) ((System.nanoTime() - started) / 1_000_000);
                switch (status) {
                    case SUCCESS -> success++;
                    case FAILED -> failure++;
                    case SKIPPED -> skipped++;
                }
                try {
                    statusService.saveItem(jobId, seq++, t.id(), historyId, status, message, ms);
                } catch (Exception e) {
                    log.error("storage_error requestId={} batchJobId={} error={}", requestId, jobId, e.toString());
                } finally {
                    MDC.remove(RequestIds.MDC_KEY);
                }
            }
            BatchStatus finalStatus;
            if (targets.isEmpty() || (failure == 0 && skipped == 0)) {
                finalStatus = BatchStatus.SUCCESS;
            } else if (success == 0) {
                finalStatus = BatchStatus.FAILED;
            } else {
                finalStatus = BatchStatus.PARTIAL;
            }
            String message = targets.isEmpty() ? "대상 매물이 없습니다."
                    : "성공 " + success + "건, 실패 " + failure + "건, 건너뜀 " + skipped + "건";
            statusService.finish(jobId, finalStatus, message);
            log.info("batch_finished jobId={} status={} success={} failure={} skipped={}", jobId, finalStatus,
                    success, failure, skipped);
        } catch (Exception e) {
            log.error("batch_failed jobId={}", jobId, e);
            try {
                statusService.finish(jobId, BatchStatus.FAILED, "배치 실행 중 오류가 발생했습니다.");
            } catch (Exception ignored) {
                log.error("storage_error batchJobId={} error={}", jobId, ignored.toString());
            }
        } finally {
            running.set(false);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<BatchJobView> list(int page, int size) {
        return PageResponse.of(jobRepository.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))),
                BatchJobView::of);
    }

    @Transactional(readOnly = true)
    public BatchJobDetail get(Long id) {
        BatchJob job = jobRepository.findById(id)
                .orElseThrow(() -> new ApiException.NotFoundException("배치 작업을 찾지 못했습니다."));
        List<BatchJobItem> items = itemRepository.findByBatchJobIdOrderBySeqAsc(id);
        List<Long> propertyIds = items.stream().map(BatchJobItem::getPropertyId).filter(java.util.Objects::nonNull)
                .distinct().toList();
        Map<Long, String> names = propertyRepository.findAllById(propertyIds).stream()
                .collect(Collectors.toMap(Property::getId, Property::getName, (a, b) -> a));
        return BatchJobDetail.of(BatchJobView.of(job), items.stream()
                .map(i -> new BatchJobDetail.Item(i.getSeq(), i.getPropertyId(), names.get(i.getPropertyId()),
                        i.getLookupHistoryId(), i.getStatus(), i.getMessage(), i.getElapsedMs()))
                .toList());
    }

    @Transactional(readOnly = true)
    public BatchJobView latest() {
        return jobRepository.findTopByOrderByIdDesc().map(BatchJobView::of).orElse(null);
    }
}
