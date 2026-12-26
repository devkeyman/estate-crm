package dev.moonjong.crmledger.property;

import dev.moonjong.crmledger.common.ApiException;
import dev.moonjong.crmledger.common.PageResponse;
import dev.moonjong.crmledger.common.Strings;
import dev.moonjong.crmledger.common.Times;
import dev.moonjong.crmledger.history.LastLookupView;
import dev.moonjong.crmledger.history.LookupHistoryRepository;
import dev.moonjong.crmledger.history.dto.LookupRow;
import dev.moonjong.crmledger.property.dto.PropertyDetail;
import dev.moonjong.crmledger.property.dto.PropertyRequest;
import dev.moonjong.crmledger.property.dto.PropertyView;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 매물 CRUD(데모용 CRM 최소 기능, 계획서 6.6). Phase 2: @Version 충돌 처리 확장 자리. */
@Service
public class PropertyService {

    private final PropertyRepository repository;
    private final LookupHistoryRepository historyRepository;
    private final Clock clock;

    public PropertyService(PropertyRepository repository, LookupHistoryRepository historyRepository, Clock clock) {
        this.repository = repository;
        this.historyRepository = historyRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<PropertyView> list(String keyword, int page, int size) {
        Page<Property> result = repository.search(Strings.blankToNull(keyword),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        List<Long> ids = result.getContent().stream().map(Property::getId).toList();
        Map<Long, LastLookupView> last = ids.isEmpty() ? Map.of()
                : historyRepository.findLastLookups(ids).stream()
                .collect(Collectors.toMap(LastLookupView::propertyId, Function.identity(), (a, b) -> a.id() > b.id() ? a : b));
        return PageResponse.of(result, p -> toView(p, last.get(p.getId())));
    }

    @Transactional(readOnly = true)
    public PropertyDetail get(Long id) {
        Property p = find(id);
        List<LookupRow> recent = historyRepository
                .findByPropertyIdOrderByCheckedAtDesc(id, PageRequest.of(0, 10)).stream()
                .map(LookupRow::of).toList();
        LastLookupView last = recent.isEmpty() ? null
                : new LastLookupView(id, recent.get(0).id(), recent.get(0).statusCode(),
                recent.get(0).checkedAt().toInstant());
        return new PropertyDetail(toView(p, last), recent);
    }

    @Transactional
    public PropertyView create(PropertyRequest req) {
        Property p = Property.create();
        apply(p, req);
        Instant now = Instant.now(clock);
        p.setCreatedAt(now);
        p.setUpdatedAt(now);
        return toView(repository.save(p), null);
    }

    @Transactional
    public PropertyView update(Long id, PropertyRequest req) {
        Property p = find(id);
        apply(p, req);
        p.setUpdatedAt(Instant.now(clock));
        repository.flush();
        LastLookupView last = historyRepository.findLastLookups(List.of(id)).stream().findFirst().orElse(null);
        return toView(p, last);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(find(id));
    }

    private Property find(Long id) {
        return repository.findById(id).orElseThrow(() -> new ApiException.NotFoundException("매물을 찾지 못했습니다."));
    }

    private static void apply(Property p, PropertyRequest req) {
        p.setName(req.name().trim());
        p.setAddress(req.address().trim());
        p.setDongHo(Strings.blankToNull(req.dongHo()));
        p.setMemo(Strings.blankToNull(req.memo()));
    }

    static PropertyView toView(Property p, LastLookupView last) {
        return new PropertyView(p.getId(), p.getName(), p.getAddress(), p.getDongHo(), p.getMemo(), p.getPnu(),
                p.getRoadAddress(), p.getJibunAddress(), Times.kst(p.getCreatedAt()), Times.kst(p.getUpdatedAt()),
                last == null ? null : new PropertyView.LastLookup(last.id(), last.statusCode(), Times.kst(last.checkedAt())));
    }
}
