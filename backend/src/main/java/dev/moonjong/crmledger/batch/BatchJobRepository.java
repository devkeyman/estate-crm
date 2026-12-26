package dev.moonjong.crmledger.batch;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BatchJobRepository extends JpaRepository<BatchJob, Long> {

    boolean existsByStatusIn(Collection<BatchStatus> statuses);

    List<BatchJob> findByStatusIn(Collection<BatchStatus> statuses);

    Optional<BatchJob> findTopByOrderByIdDesc();
}
