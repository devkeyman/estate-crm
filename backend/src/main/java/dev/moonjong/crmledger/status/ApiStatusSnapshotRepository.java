package dev.moonjong.crmledger.status;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApiStatusSnapshotRepository extends JpaRepository<ApiStatusSnapshot, Long> {

    Optional<ApiStatusSnapshot> findTopByServiceOrderByCheckedAtDescIdDesc(String service);

    List<ApiStatusSnapshot> findByCheckedAtGreaterThanEqualOrderByCheckedAtDescIdDesc(Instant from);
}
