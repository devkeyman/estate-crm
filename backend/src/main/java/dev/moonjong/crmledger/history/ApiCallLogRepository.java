package dev.moonjong.crmledger.history;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ApiCallLogRepository extends JpaRepository<ApiCallLog, Long> {

    List<ApiCallLog> findByRequestIdOrderByIdAsc(String requestId);

    /** 최근 N시간 오류 건수(서비스별). */
    @Query("select a.service, count(a) from ApiCallLog a where a.calledAt >= :from and a.errorCode is not null group by a.service")
    List<Object[]> countErrorsSince(@Param("from") Instant from);
}
