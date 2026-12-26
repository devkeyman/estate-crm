package dev.moonjong.crmledger.lookup;

import dev.moonjong.crmledger.common.ServiceStatus;
import dev.moonjong.crmledger.common.StatusCode;
import dev.moonjong.crmledger.common.StatusInfo;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * 주소 확정 후 전체 상태 계산(계획서 6.4(2)). 부수 효과 없는 순수 함수.
 * <ul>
 *   <li>하나라도 MISMATCH → TARGET_MISMATCH(409)</li>
 *   <li>둘 다 OK → OK</li>
 *   <li>둘 다 NOT_FOUND → PARTIAL("조회된 대장과 토지이용계획이 없습니다")</li>
 *   <li>한쪽이 OK 또는 NOT_FOUND이고 다른 쪽이 NOT_FOUND/오류 → PARTIAL</li>
 *   <li>둘 다 오류 → 우선순위가 높은 오류 코드(설정 → 인증 → 한도 → 타임아웃 → 업스트림 오류).
 *       둘 다 인증/설정 오류면 해당 AUTH_ERROR/CONFIG_ERROR, 섞이면 CONFIG_ERROR</li>
 * </ul>
 */
public final class LookupStatusCalculator {

    public static final String MSG_OK = "건축물대장과 토지이용계획을 모두 조회했습니다.";
    public static final String MSG_BOTH_NOT_FOUND = "조회된 대장과 토지이용계획이 없습니다";

    private static final List<ServiceStatus> ERROR_PRIORITY = List.of(
            ServiceStatus.NOT_CONFIGURED, ServiceStatus.AUTH_ERROR, ServiceStatus.RATE_LIMITED,
            ServiceStatus.TIMEOUT, ServiceStatus.ERROR);

    private LookupStatusCalculator() {
    }

    public static StatusInfo calculate(ServiceStatus building, String buildingMessage,
                                       ServiceStatus landUse, String landUseMessage) {
        if (building == ServiceStatus.MISMATCH || landUse == ServiceStatus.MISMATCH) {
            return StatusInfo.of(StatusCode.TARGET_MISMATCH);
        }
        if (building == ServiceStatus.OK && landUse == ServiceStatus.OK) {
            return StatusInfo.of(StatusCode.OK, MSG_OK);
        }
        if (building == ServiceStatus.NOT_FOUND && landUse == ServiceStatus.NOT_FOUND) {
            return StatusInfo.of(StatusCode.PARTIAL, MSG_BOTH_NOT_FOUND);
        }
        boolean buildingAnswered = !building.isFailure();
        boolean landUseAnswered = !landUse.isFailure();
        if (buildingAnswered || landUseAnswered) {
            StringBuilder sb = new StringBuilder("일부만 조회됐습니다.");
            if (building != ServiceStatus.OK) {
                sb.append(" 건축물대장: ").append(buildingMessage == null ? building.name() : buildingMessage);
            }
            if (landUse != ServiceStatus.OK) {
                sb.append(" 토지이용계획: ").append(landUseMessage == null ? landUse.name() : landUseMessage);
            }
            return StatusInfo.of(StatusCode.PARTIAL, sb.toString());
        }
        ServiceStatus worst = Stream.of(building, landUse)
                .min(Comparator.comparingInt(ERROR_PRIORITY::indexOf))
                .orElseThrow();
        String message = worst == building ? buildingMessage : landUseMessage;
        StatusCode code = worst.toStatusCode();
        return StatusInfo.of(code, message == null ? code.defaultMessage() : code.defaultMessage() + " (" + message + ")");
    }
}
