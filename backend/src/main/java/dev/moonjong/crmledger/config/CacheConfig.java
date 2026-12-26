package dev.moonjong.crmledger.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.List;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Spring Cache + Caffeine, TTL 600초·최대 1000건(계획서 4.5). Phase 2: Redis 검토 자리. */
@Configuration
@EnableCaching
public class CacheConfig {

    public static final String ADDRESS_SEARCH = "addressSearch";
    public static final String BUILDING = "building";
    public static final String LAND_USE = "landUse";

    @Bean
    public CacheManager cacheManager(AppProperties props) {
        CaffeineCacheManager manager = new CaffeineCacheManager();
        manager.setCaffeine(Caffeine.newBuilder()
                .expireAfterWrite(props.cache().ttl())
                .maximumSize(props.cache().maxSize())
                .recordStats());
        manager.setCacheNames(List.of(ADDRESS_SEARCH, BUILDING, LAND_USE));
        manager.setAllowNullValues(false);
        return manager;
    }
}
