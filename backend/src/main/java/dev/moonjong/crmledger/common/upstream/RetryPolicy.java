package dev.moonjong.crmledger.common.upstream;

import dev.moonjong.crmledger.config.AppProperties;
import java.time.Duration;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * 재시도 규칙(계획서 4.5·7.8): transport 오류·5xx·429만 최대 2회, 0.5초 → 1.5초 백오프.
 * 인증 4xx 등 나머지 4xx는 재시도하지 않는다.
 */
@Component
public class RetryPolicy {

    private final List<Duration> backoffs;

    public RetryPolicy(AppProperties props) {
        this.backoffs = List.copyOf(props.retry().backoffs());
    }

    public int maxAttempts() {
        return backoffs.size() + 1;
    }

    /** attempt는 0부터. 다음 시도 전 기다릴 시간. */
    public Duration backoff(int attempt) {
        return backoffs.get(Math.min(attempt, backoffs.size() - 1));
    }

    public boolean retryableStatus(int httpStatus) {
        return httpStatus == 429 || httpStatus >= 500;
    }
}
