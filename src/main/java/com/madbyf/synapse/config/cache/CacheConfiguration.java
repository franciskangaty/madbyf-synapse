package com.madbyf.synapse.config.cache;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Enables Spring caching and provides an in-memory cache manager. */
@Configuration
@EnableCaching
public class CacheConfiguration {

    public static final String AUDIT_HISTORY_CACHE = "auditHistory";

    @Bean
    CacheManager cacheManager() {
        return new ConcurrentMapCacheManager(AUDIT_HISTORY_CACHE);
    }
}
