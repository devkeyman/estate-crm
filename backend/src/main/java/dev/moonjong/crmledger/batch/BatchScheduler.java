package dev.moonjong.crmledger.batch;

import dev.moonjong.crmledger.address.JusoClient;
import dev.moonjong.crmledger.building.BuildingHubClient;
import dev.moonjong.crmledger.common.ApiException;
import dev.moonjong.crmledger.landuse.VWorldClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 매일 07:00(Asia/Seoul) 매물 재검증. 외부 API 키가 하나도 없으면 외부 호출 없이 건너뛴다. */
@Component
public class BatchScheduler {

    private static final Logger log = LoggerFactory.getLogger(BatchScheduler.class);

    private final BatchService batchService;
    private final JusoClient jusoClient;
    private final BuildingHubClient buildingClient;
    private final VWorldClient vworldClient;

    public BatchScheduler(BatchService batchService, JusoClient jusoClient, BuildingHubClient buildingClient,
                          VWorldClient vworldClient) {
        this.batchService = batchService;
        this.jusoClient = jusoClient;
        this.buildingClient = buildingClient;
        this.vworldClient = vworldClient;
    }

    @Scheduled(cron = "${app.batch.cron:0 0 7 * * *}", zone = "Asia/Seoul")
    public void daily() {
        if (!jusoClient.configured() && !buildingClient.configured() && !vworldClient.configured()) {
            log.info("batch_schedule_skipped reason=CONFIG_MISSING");
            return;
        }
        try {
            batchService.start(BatchJobType.PROPERTY_REVERIFY, TriggerType.SCHEDULE);
        } catch (ApiException e) {
            log.info("batch_schedule_skipped reason={}", e.getMessage());
        }
    }
}
