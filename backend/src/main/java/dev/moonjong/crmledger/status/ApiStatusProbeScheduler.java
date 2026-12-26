package dev.moonjong.crmledger.status;

import dev.moonjong.crmledger.common.RequestIds;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 주기 점검. 간격은 app.status.probe-interval(기본 30분). 스케줄링은 SchedulingConfig가 켠다(테스트에서는 꺼짐). */
@Component
public class ApiStatusProbeScheduler {

    private static final Logger log = LoggerFactory.getLogger(ApiStatusProbeScheduler.class);

    private final ApiStatusService service;

    public ApiStatusProbeScheduler(ApiStatusService service) {
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${app.status.probe-interval:30m}", initialDelayString = "${app.status.probe-initial-delay:1m}")
    public void probe() {
        MDC.put(RequestIds.MDC_KEY, RequestIds.newId());
        try {
            service.probe(24);
        } catch (Exception e) {
            log.error("api_status_probe_failed", e);
        } finally {
            MDC.remove(RequestIds.MDC_KEY);
        }
    }
}
