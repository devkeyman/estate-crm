package dev.moonjong.crmledger.address;

import dev.moonjong.crmledger.address.dto.Candidate;
import dev.moonjong.crmledger.common.StatusCode;
import java.util.List;

/**
 * 주소 단계 결과. code가 OK면 candidates 1건 이상(정렬됨).
 * lookup에서는 1건이면 자동 확정, 2건 이상이면 NEED_SELECTION으로 바꿔 쓴다.
 */
public record AddressOutcome(StatusCode code, String message, int totalCount, List<Candidate> candidates) {

    public boolean ok() {
        return code == StatusCode.OK;
    }
}
