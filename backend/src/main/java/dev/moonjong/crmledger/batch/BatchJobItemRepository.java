package dev.moonjong.crmledger.batch;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BatchJobItemRepository extends JpaRepository<BatchJobItem, Long> {

    List<BatchJobItem> findByBatchJobIdOrderBySeqAsc(Long batchJobId);
}
