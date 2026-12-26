package dev.moonjong.crmledger.common;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** 페이지 목록: {"items","page","size","total_elements","total_pages"} (page는 0부터) */
public record PageResponse<T>(List<T> items, int page, int size, long totalElements, int totalPages) {

    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(page.getContent().stream().map(mapper).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
