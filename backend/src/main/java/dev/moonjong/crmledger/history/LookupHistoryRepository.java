package dev.moonjong.crmledger.history;

import dev.moonjong.crmledger.common.StatusCode;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LookupHistoryRepository extends JpaRepository<LookupHistory, Long>,
        JpaSpecificationExecutor<LookupHistory> {

    /** 상세 화면: 후보까지 한 번에(지연 로딩은 서비스 경계 안에서만, OSIV 끔). */
    @EntityGraph(attributePaths = {"candidates"})
    @Query("select h from LookupHistory h where h.id = :id")
    Optional<LookupHistory> findDetailById(@Param("id") Long id);

    List<LookupHistory> findByPropertyIdOrderByCheckedAtDesc(Long propertyId, Pageable pageable);

    /** 매물 목록의 최근 조회 1건씩(N+1 방지: 한 쿼리로). */
    @Query("""
            select new dev.moonjong.crmledger.history.LastLookupView(h.propertyId, h.id, h.statusCode, h.checkedAt)
            from LookupHistory h
            where h.propertyId in :ids
              and h.checkedAt = (select max(h2.checkedAt) from LookupHistory h2 where h2.propertyId = h.propertyId)
            """)
    List<LastLookupView> findLastLookups(@Param("ids") Collection<Long> ids);

    long countByCheckedAtGreaterThanEqual(Instant from);

    @Query("select count(h) from LookupHistory h where h.checkedAt >= :from and h.statusCode not in :codes")
    long countFailuresSince(@Param("from") Instant from, @Param("codes") Collection<StatusCode> codes);

    @Query("select h.statusCode, count(h) from LookupHistory h where h.checkedAt >= :from group by h.statusCode")
    List<Object[]> countByStatusSince(@Param("from") Instant from);

    List<LookupHistory> findTop10ByOrderByCheckedAtDescIdDesc();

    List<LookupHistory> findTop5ByStatusCodeNotInOrderByCheckedAtDescIdDesc(Collection<StatusCode> codes);
}
