package dev.moonjong.crmledger.building;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.address.ParcelKey;
import dev.moonjong.crmledger.building.dto.BuildingResult;
import dev.moonjong.crmledger.building.dto.BuildingSummary;
import dev.moonjong.crmledger.building.dto.BuildingTitleRow;
import dev.moonjong.crmledger.common.ServiceStatus;
import dev.moonjong.crmledger.common.upstream.UpstreamFailure;
import dev.moonjong.crmledger.common.upstream.UpstreamResult;
import dev.moonjong.crmledger.config.CacheConfig;
import dev.moonjong.crmledger.lookup.TargetMatcher;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/** 건축물대장 조회(캐시)와 요약 조립(계획서 4.3 요약 로직, 6.2). */
@Service
public class BuildingService {

    public static final String MSG_NOT_FOUND = "등록된 건축물대장이 없습니다.";
    public static final String MSG_MISMATCH = "요청한 필지와 응답이 달라 결과를 표시하지 않습니다.";

    private final BuildingHubClient client;

    public BuildingService(BuildingHubClient client) {
        this.client = client;
    }

    @Cacheable(cacheNames = CacheConfig.BUILDING, key = "'recap|' + #parcel.cacheKey()", unless = "!#result.success()")
    public UpstreamResult<List<JsonNode>> fetchRecap(ParcelKey parcel) {
        return client.fetch(BuildingHubClient.OP_RECAP, parcel);
    }

    @Cacheable(cacheNames = CacheConfig.BUILDING, key = "'title|' + #parcel.cacheKey()", unless = "!#result.success()")
    public UpstreamResult<List<JsonNode>> fetchTitle(ParcelKey parcel) {
        return client.fetch(BuildingHubClient.OP_TITLE, parcel);
    }

    /** 총괄표제부·표제부 결과를 하나의 building 객체로 합친다(부수 효과 없음). Phase 2: 직전 스냅샷과 비교하는 변경 감지 자리. */
    public BuildingResult assemble(ParcelKey parcel, UpstreamResult<List<JsonNode>> recap,
                                   UpstreamResult<List<JsonNode>> title) {
        Map<String, JsonNode> raw = new LinkedHashMap<>();
        raw.put(BuildingHubClient.OP_RECAP, recap.raw());
        raw.put(BuildingHubClient.OP_TITLE, title.raw());

        if (!recap.success() || !title.success()) {
            UpstreamFailure worst = Stream.of(recap, title)
                    .filter(r -> !r.success())
                    .map(UpstreamResult::failure)
                    .min(Comparator.comparingInt(Enum::ordinal))
                    .orElseThrow();
            String message;
            if (recap.failure() == UpstreamFailure.NOT_CONFIGURED && title.failure() == UpstreamFailure.NOT_CONFIGURED) {
                message = recap.message();
            } else {
                List<String> parts = new ArrayList<>();
                if (!recap.success()) {
                    parts.add("총괄표제부: " + recap.message());
                }
                if (!title.success()) {
                    parts.add("표제부: " + title.message());
                }
                message = String.join(" / ", parts);
            }
            return new BuildingResult(worst.toServiceStatus(), BuildingResult.SOURCE, null, null, List.of(), List.of(),
                    message, 0, List.of(), raw);
        }

        List<JsonNode> recapItems = recap.data();
        List<JsonNode> titleItems = title.data();
        int total = recapItems.size() + titleItems.size();
        if (total == 0) {
            return new BuildingResult(ServiceStatus.NOT_FOUND, BuildingResult.SOURCE, null, null, List.of(), List.of(),
                    MSG_NOT_FOUND, 0, List.of(), raw);
        }
        TargetMatcher.Split recapSplit = TargetMatcher.splitBuilding(recapItems, parcel);
        TargetMatcher.Split titleSplit = TargetMatcher.splitBuilding(titleItems, parcel);
        int excluded = recapSplit.excluded() + titleSplit.excluded();
        if (recapSplit.matched().isEmpty() && titleSplit.matched().isEmpty()) {
            return new BuildingResult(ServiceStatus.MISMATCH, BuildingResult.SOURCE, null, null, List.of(), List.of(),
                    MSG_MISMATCH, excluded, List.of(), raw);
        }
        List<String> warnings = new ArrayList<>();
        if (excluded > 0) {
            warnings.add("일부 응답이 요청 필지와 달라 제외했습니다 " + excluded + "건");
        }
        List<JsonNode> matchedAll = new ArrayList<>(recapSplit.matched());
        matchedAll.addAll(titleSplit.matched());
        warnings.addAll(TargetMatcher.buildingAuxWarnings(matchedAll, parcel));

        boolean useRecap = !recapSplit.matched().isEmpty();
        JsonNode basis = useRecap ? recapSplit.matched().get(0) : titleSplit.matched().get(0);
        return new BuildingResult(ServiceStatus.OK, BuildingResult.SOURCE,
                useRecap ? "총괄표제부" : "표제부",
                summary(basis),
                titleSplit.matched().stream().map(BuildingService::row).toList(),
                recapSplit.matched().stream().map(BuildingService::row).toList(),
                null, excluded, List.copyOf(warnings), raw);
    }

    static BuildingSummary summary(JsonNode n) {
        return new BuildingSummary(
                BuildingFields.str(n, "bldNm"),
                BuildingFields.str(n, "regstrGbCdNm"),
                BuildingFields.str(n, "regstrKindCdNm"),
                BuildingFields.str(n, "mainPurpsCdNm"),
                BuildingFields.str(n, "etcPurps"),
                BuildingFields.str(n, "strctCdNm"),
                BuildingFields.str(n, "roofCdNm"),
                BuildingFields.decimal(n, "platArea"),
                BuildingFields.decimal(n, "archArea"),
                BuildingFields.decimal(n, "totArea"),
                BuildingFields.decimal(n, "bcRat"),
                BuildingFields.decimal(n, "vlRat"),
                BuildingFields.decimal(n, "vlRatEstmTotArea"),
                BuildingFields.decimal(n, "totDongTotArea"),
                BuildingFields.integer(n, "grndFlrCnt"),
                BuildingFields.integer(n, "ugrndFlrCnt"),
                BuildingFields.integer(n, "hhldCnt"),
                BuildingFields.integer(n, "fmlyCnt"),
                BuildingFields.integer(n, "hoCnt"),
                BuildingFields.integer(n, "atchBldCnt"),
                BuildingFields.integer(n, "rideUseElvtCnt"),
                BuildingFields.decimal(n, "heit"),
                BuildingFields.isoDate(n, "useAprDay"),
                BuildingFields.isoDate(n, "pmsDay"),
                BuildingFields.isoDate(n, "stcnsDay"),
                BuildingFields.isoDate(n, "crtnDay"),
                BuildingFields.seismic(n),
                BuildingFields.str(n, "rserthqkAblty"),
                BuildingFields.str(n, "platPlc"),
                BuildingFields.str(n, "newPlatPlc"));
    }

    static BuildingTitleRow row(JsonNode n) {
        return new BuildingTitleRow(
                BuildingFields.str(n, "bldNm"),
                BuildingFields.str(n, "dongNm"),
                BuildingFields.str(n, "mainPurpsCdNm"),
                BuildingFields.str(n, "platPlc"),
                BuildingFields.str(n, "newPlatPlc"),
                BuildingFields.decimal(n, "platArea"),
                BuildingFields.decimal(n, "totArea"),
                BuildingFields.integer(n, "grndFlrCnt"),
                BuildingFields.integer(n, "ugrndFlrCnt"),
                BuildingFields.isoDate(n, "useAprDay"),
                n);
    }
}
