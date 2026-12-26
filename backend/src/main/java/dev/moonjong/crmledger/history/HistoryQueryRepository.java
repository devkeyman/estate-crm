package dev.moonjong.crmledger.history;

import dev.moonjong.crmledger.history.dto.LookupSearchCondition;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * 수집 이력 검색 경계. Phase 1 구현은 Spring Data JPA Specification(SpecificationHistoryQueryRepository).
 * Phase 2: 필터가 복잡해지면 QueryDSL 구현으로 바꾸되 이 인터페이스는 유지한다.
 */
public interface HistoryQueryRepository {

    Page<LookupHistory> search(LookupSearchCondition condition, Pageable pageable);
}
