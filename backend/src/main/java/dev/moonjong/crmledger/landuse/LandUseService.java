package dev.moonjong.crmledger.landuse;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.address.ParcelKey;
import dev.moonjong.crmledger.common.ServiceStatus;
import dev.moonjong.crmledger.common.upstream.JsonBodies;
import dev.moonjong.crmledger.common.upstream.UpstreamResult;
import dev.moonjong.crmledger.config.CacheConfig;
import dev.moonjong.crmledger.landuse.dto.LandUseItemRow;
import dev.moonjong.crmledger.landuse.dto.LandUseResult;
import dev.moonjong.crmledger.lookup.TargetMatcher;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/** 토지이용계획 조회(캐시)와 분류·정렬(계획서 4.4 파싱·표시, 6.3). */
@Service
public class LandUseService {

    public static final String MSG_NOT_FOUND = "토지이용계획 정보가 없습니다.";
    public static final String MSG_MISMATCH = "요청한 필지와 응답이 달라 결과를 표시하지 않습니다.";
    static final String INCLUDED = "포함";
    static final String CONFLICT = "저촉";

    private final VWorldClient client;

    public LandUseService(VWorldClient client) {
        this.client = client;
    }

    @Cacheable(cacheNames = CacheConfig.LAND_USE, key = "#pnu", unless = "!#result.success()")
    public UpstreamResult<List<JsonNode>> fetch(String pnu) {
        return client.fetch(pnu);
    }

    /** 부수 효과 없음. parcel은 보조 지번 경고용(없으면 PNU에서 만든다). */
    public LandUseResult assemble(String pnu, UpstreamResult<List<JsonNode>> result) {
        JsonNode raw = result.raw();
        if (!result.success()) {
            return new LandUseResult(result.failure().toServiceStatus(), LandUseResult.SOURCE, pnu, List.of(), List.of(),
                    List.of(), List.of(), null, result.message(), List.of(), raw);
        }
        List<JsonNode> fields = result.data();
        if (fields.isEmpty()) {
            return new LandUseResult(ServiceStatus.NOT_FOUND, LandUseResult.SOURCE, pnu, List.of(), List.of(), List.of(),
                    List.of(), null, MSG_NOT_FOUND, List.of(), raw);
        }
        if (TargetMatcher.landUseMismatch(fields, pnu)) {
            return new LandUseResult(ServiceStatus.MISMATCH, LandUseResult.SOURCE, pnu, List.of(), List.of(), List.of(),
                    List.of(), null, MSG_MISMATCH, List.of(), raw);
        }
        List<LandUseItemRow> items = normalize(fields);
        List<String> warnings = ParcelKey.validPnu(pnu)
                ? TargetMatcher.landUseAuxWarnings(fields, ParcelKey.fromPnu(pnu))
                : List.of();
        String updatedAt = items.stream().map(LandUseItemRow::updated).filter(Objects::nonNull)
                .max(Comparator.naturalOrder()).orElse(null);
        return new LandUseResult(ServiceStatus.OK, LandUseResult.SOURCE, pnu, items, representative(items),
                names(items, INCLUDED), names(items, CONFLICT), updatedAt, null, warnings, raw);
    }

    /** (code, name, cnflc) 기준 중복 제거 후 포함 → 저촉 → 기타 순으로 정렬(원래 순서 유지). */
    static List<LandUseItemRow> normalize(List<JsonNode> fields) {
        Map<String, LandUseItemRow> unique = new LinkedHashMap<>();
        for (JsonNode f : fields) {
            String name = blankToNull(JsonBodies.text(f, "prposAreaDstrcCodeNm"));
            String code = blankToNull(JsonBodies.text(f, "prposAreaDstrcCode"));
            String cnflc = blankToNull(JsonBodies.text(f, "cnflcAtNm"));
            if (cnflc == null) {
                String at = JsonBodies.text(f, "cnflcAt");
                cnflc = "1".equals(at) ? INCLUDED : "2".equals(at) ? CONFLICT : null;
            }
            String updated = blankToNull(JsonBodies.text(f, "lastUpdtDt"));
            String key = code + "|" + name + "|" + cnflc;
            unique.putIfAbsent(key, new LandUseItemRow(name, code, cnflc, updated));
        }
        List<LandUseItemRow> list = new ArrayList<>(unique.values());
        list.sort(Comparator.comparingInt(LandUseService::cnflcOrder));
        return List.copyOf(list);
    }

    private static int cnflcOrder(LandUseItemRow r) {
        if (INCLUDED.equals(r.cnflc())) {
            return 0;
        }
        return CONFLICT.equals(r.cnflc()) ? 1 : 2;
    }

    /**
     * 대표 용도지역(참고용): UQA로 시작하는 항목 중 가장 세부적인 것. 세부 정도는 코드 4번째 자리부터 0·X가 아닌 숫자 개수로 본다
     * (UQA01X 도시지역 1, UQA220 일반상업지역 2, UQA111 제1종전용주거지역 3). 포함 항목을 우선한다.
     * 없으면 이름에 "지역"이 들어간 첫 항목.
     */
    static List<String> representative(List<LandUseItemRow> items) {
        List<LandUseItemRow> uqa = items.stream()
                .filter(r -> r.code() != null && r.code().toUpperCase().startsWith("UQA") && r.name() != null)
                .toList();
        List<LandUseItemRow> pool = uqa.stream().filter(r -> INCLUDED.equals(r.cnflc())).toList();
        if (pool.isEmpty()) {
            pool = uqa;
        }
        if (!pool.isEmpty()) {
            int best = pool.stream().mapToInt(r -> specificity(r.code())).max().orElse(0);
            LinkedHashSet<String> names = new LinkedHashSet<>();
            pool.stream().filter(r -> specificity(r.code()) == best).forEach(r -> names.add(r.name()));
            return List.copyOf(names);
        }
        return items.stream().map(LandUseItemRow::name).filter(n -> n != null && n.contains("지역"))
                .findFirst().map(List::of).orElse(List.of());
    }

    static int specificity(String code) {
        int score = 0;
        for (char c : code.substring(Math.min(3, code.length())).toCharArray()) {
            if (Character.isDigit(c) && c != '0') {
                score++;
            }
        }
        return score;
    }

    private static List<String> names(List<LandUseItemRow> items, String cnflc) {
        LinkedHashSet<String> names = new LinkedHashSet<>();
        items.stream().filter(r -> cnflc.equals(r.cnflc()) && r.name() != null).forEach(r -> names.add(r.name()));
        return List.copyOf(names);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
