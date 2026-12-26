package dev.moonjong.crmledger.lookup;

import dev.moonjong.crmledger.address.ParcelKey;
import dev.moonjong.crmledger.lookup.dto.OfficialDocument;
import dev.moonjong.crmledger.lookup.dto.OfficialDocuments;

/**
 * 공식 발급본(등기부등본·지적도 등본) 제공자. 지금은 미연동 스텁(StubOfficialDocsProvider)만 있다.
 * 운영 단계에서 CODEF 어댑터(등기부등본)와 대행·정부24 반자동 어댑터(지적도 등본)로 교체할 자리다.
 */
public interface OfficialDocsProvider {

    OfficialDocument fetchRegistry(ParcelKey parcel);

    OfficialDocument fetchCadastralMap(ParcelKey parcel);

    default OfficialDocuments slots(ParcelKey parcel) {
        return new OfficialDocuments(fetchRegistry(parcel), fetchCadastralMap(parcel));
    }
}
