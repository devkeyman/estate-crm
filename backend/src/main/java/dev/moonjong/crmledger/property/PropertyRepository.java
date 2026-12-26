package dev.moonjong.crmledger.property;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface PropertyRepository extends JpaRepository<Property, Long> {

    @Query("""
            select p from Property p
            where (:keyword is null
                   or lower(p.name) like lower(concat('%', cast(:keyword as string), '%'))
                   or lower(p.address) like lower(concat('%', cast(:keyword as string), '%')))
            """)
    Page<Property> search(@Param("keyword") String keyword, Pageable pageable);

    List<Property> findAllByOrderByIdAsc();
}
