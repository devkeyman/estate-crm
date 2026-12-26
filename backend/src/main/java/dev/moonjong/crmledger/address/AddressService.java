package dev.moonjong.crmledger.address;

import dev.moonjong.crmledger.address.dto.Candidate;
import dev.moonjong.crmledger.common.StatusCode;
import dev.moonjong.crmledger.common.upstream.UpstreamResult;
import dev.moonjong.crmledger.config.CacheConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/** 주소 검색(캐시)과 후보 정렬·필지 변환(계획서 4.2, 6.1). */
@Service
public class AddressService {

    public static final String SOURCE = "행정안전부 도로명주소 검색 API";

    private final JusoClient jusoClient;

    public AddressService(JusoClient jusoClient) {
        this.jusoClient = jusoClient;
    }

    /** 캐시는 성공 결과만 담는다(실패가 10분 동안 남지 않게). 프록시 기반이므로 다른 빈에서 불러야 적용된다. */
    @Cacheable(cacheNames = CacheConfig.ADDRESS_SEARCH, key = "#keyword + '|' + #count", unless = "!#result.success()")
    public UpstreamResult<JusoSearchData> search(String keyword, int count) {
        return jusoClient.search(keyword, count);
    }

    /** 검색 결과를 상태와 정렬된 후보 목록으로 바꾼다(부수 효과 없음). */
    public AddressOutcome interpret(String query, UpstreamResult<JusoSearchData> result) {
        if (!result.success()) {
            return new AddressOutcome(result.failure().toStatusCode(), result.message(), 0, List.of());
        }
        JusoSearchData data = result.data();
        if (data.totalCount() == 0) {
            return new AddressOutcome(StatusCode.NOT_FOUND, "주소를 찾지 못했습니다.", 0, List.of());
        }
        List<Candidate> candidates = new ArrayList<>();
        for (JusoItem item : data.items()) {
            Candidate c = toCandidate(item);
            if (c != null) {
                candidates.add(c);
            }
        }
        if (candidates.isEmpty()) {
            return new AddressOutcome(StatusCode.UPSTREAM_ERROR,
                    "주소 검색 결과에서 올바른 PNU(19자리)를 만들지 못했습니다.", data.totalCount(), List.of());
        }
        return new AddressOutcome(StatusCode.OK, null, data.totalCount(), sort(query, candidates));
    }

    /** 후보 정렬(계획서 4.2): 지번 문자열이 정확히 같은 후보 → 검색어가 도로명에 포함된 후보 → 건물명 있는 후보. */
    static List<Candidate> sort(String query, List<Candidate> candidates) {
        String q = normalize(query);
        Comparator<Candidate> cmp = Comparator
                .comparing((Candidate c) -> !q.equals(normalize(c.jibunAddress())))
                .thenComparing(c -> c.roadAddress() == null || !normalize(c.roadAddress()).contains(q))
                .thenComparing(c -> c.buildingName() == null || c.buildingName().isBlank());
        return candidates.stream().sorted(cmp).toList();
    }

    static String normalize(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("번지", "").replaceAll("\\s+", "");
    }

    /** 변환 실패(admCd 형식 오류, PNU 19자리 아님)면 null. */
    public static Candidate toCandidate(JusoItem item) {
        ParcelFields p;
        try {
            p = ParcelFields.from(item);
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (!p.validPnu()) {
            return null;
        }
        return new Candidate(
                emptyToNull(item.roadAddr()),
                canonicalJibun(item, p),
                emptyToNull(item.bdNm()),
                emptyToNull(item.zipNo()),
                p.admCd(), p.sigunguCd(), p.bjdongCd(), p.platGbCd(), ParcelKey.platGbLabel(p.platGbCd()),
                p.bun(), p.ji(), p.pnu(),
                emptyToNull(item.emdNm()),
                emptyToNull(item.bdMgtSn()),
                emptyToNull(item.bdKdcd()),
                item.raw());
    }

    /** 지번주소에서 건물명을 뺀 표준형: 시도 시군구 읍면동 [리] [산]본번[-부번]. */
    static String canonicalJibun(JusoItem item, ParcelFields p) {
        if (item.siNm() == null || item.emdNm() == null) {
            return emptyToNull(item.jibunAddr());
        }
        List<String> parts = new ArrayList<>();
        for (String s : new String[]{item.siNm(), item.sggNm(), item.emdNm(), item.liNm()}) {
            if (s != null && !s.isBlank()) {
                parts.add(s.trim());
            }
        }
        parts.add(p.toKey().jibunNumber());
        return String.join(" ", parts.stream().filter(Objects::nonNull).toList());
    }

    private static String emptyToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
