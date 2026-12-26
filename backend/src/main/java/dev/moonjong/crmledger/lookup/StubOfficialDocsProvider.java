package dev.moonjong.crmledger.lookup;

import dev.moonjong.crmledger.address.ParcelKey;
import dev.moonjong.crmledger.lookup.dto.OfficialDocument;
import org.springframework.stereotype.Component;

/** 계획서 6.5의 고정 JSON을 그대로 돌려주는 미연동 스텁. */
@Component
public class StubOfficialDocsProvider implements OfficialDocsProvider {

    static final OfficialDocument REGISTRY = new OfficialDocument(
            "등기부등본", false, "CODEF (클라이언트 현재 사용 중)", "NOT_INTEGRATED",
            "이 PoC에서는 조회하지 않습니다. 운영 단계에서 CODEF 발급 API로 연동할 예정입니다.");

    static final OfficialDocument CADASTRAL_MAP = new OfficialDocument(
            "지적도 등본", false, "대행사 3자 발급 또는 정부24 반자동", "NOT_INTEGRATED",
            "이 PoC에서는 조회하지 않습니다. 공식 발급본은 대행 또는 정부24 반자동 경로로 연동할 예정입니다.");

    @Override
    public OfficialDocument fetchRegistry(ParcelKey parcel) {
        return REGISTRY;
    }

    @Override
    public OfficialDocument fetchCadastralMap(ParcelKey parcel) {
        return CADASTRAL_MAP;
    }
}
