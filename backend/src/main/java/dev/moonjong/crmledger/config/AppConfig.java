package dev.moonjong.crmledger.config;

import dev.moonjong.crmledger.common.Times;
import java.time.Clock;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    /** checked_at 등 시각은 이 Clock으로 만든다(테스트에서 고정 가능, 계획서 7.6). */
    @Bean
    public Clock clock() {
        return Clock.system(Times.ZONE);
    }

    /** 외부 API 병렬 fan-out과 배치 비동기 실행에 쓰는 가상 스레드 Executor(계획서 7.8). */
    @Bean(destroyMethod = "close")
    public ExecutorService virtualExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
