package dev.moonjong.crmledger.common;

import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.MDC;

/** request_id(8자리 hex) 생성과 현재 값 조회. 요청 밖(배치·스케줄러)에서는 새로 만든다. */
public final class RequestIds {

    public static final String MDC_KEY = "requestId";
    public static final String HEADER = "X-Request-Id";

    private RequestIds() {
    }

    public static String newId() {
        return String.format("%08x", ThreadLocalRandom.current().nextInt());
    }

    public static String current() {
        String id = MDC.get(MDC_KEY);
        return id != null ? id : newId();
    }
}
