package dev.moonjong.crmledger.history;

import dev.moonjong.crmledger.common.Times;
import dev.moonjong.crmledger.history.dto.LookupSearchCondition;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

@Repository
public class SpecificationHistoryQueryRepository implements HistoryQueryRepository {

    private final LookupHistoryRepository repository;

    public SpecificationHistoryQueryRepository(LookupHistoryRepository repository) {
        this.repository = repository;
    }

    @Override
    public Page<LookupHistory> search(LookupSearchCondition c, Pageable pageable) {
        return repository.findAll(toSpec(c), pageable);
    }

    static Specification<LookupHistory> toSpec(LookupSearchCondition c) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (c.status() != null) {
                ps.add(cb.equal(root.get("statusCode"), c.status()));
            }
            if (c.source() != null) {
                ps.add(cb.equal(root.get("source"), c.source()));
            }
            if (c.from() != null) {
                ps.add(cb.greaterThanOrEqualTo(root.get("checkedAt"), c.from().atStartOfDay(Times.ZONE).toInstant()));
            }
            if (c.to() != null) {
                ps.add(cb.lessThan(root.get("checkedAt"), c.to().plusDays(1).atStartOfDay(Times.ZONE).toInstant()));
            }
            if (c.q() != null && !c.q().isBlank()) {
                String like = "%" + c.q().trim().toLowerCase().replace("%", "\\%").replace("_", "\\_") + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("queryText")), like, '\\'),
                        cb.like(cb.lower(root.get("roadAddress")), like, '\\'),
                        cb.like(cb.lower(root.get("jibunAddress")), like, '\\'),
                        cb.like(cb.lower(root.get("selectedPnu")), like, '\\'),
                        cb.like(cb.lower(root.get("requestId")), like, '\\')));
            }
            return cb.and(ps.toArray(Predicate[]::new));
        };
    }
}
