package com.github.seecret1.cachefallback;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@ConfigurationProperties(prefix = "app.cache")
public class CacheFallbackProperties {

    private List<String> cacheNames = new ArrayList<>();

    private Map<String, CacheProperties> caches = new HashMap<>();

    private FallbackProperties fallback = new FallbackProperties();

    public Duration redisTtl(String cacheName) {
        CacheProperties cache = caches.get(cacheName);
        if (cache != null && isPositive(cache.getExpiry())) {
            return cache.getExpiry();
        }
        return fallback.getRedisDefaultTtl();
    }

    public Duration localTtl(String cacheName) {
        CacheProperties cache = caches.get(cacheName);
        if (cache != null && isPositive(cache.getLocalExpiry())) {
            return cache.getLocalExpiry();
        }
        return fallback.getLocalDefaultTtl();
    }

    public long maximumSize(String cacheName) {
        CacheProperties cache = caches.get(cacheName);
        if (cache != null && cache.getMaximumSize() != null && cache.getMaximumSize() > 0) {
            return cache.getMaximumSize();
        }
        return fallback.getMaximumSize();
    }

    private static boolean isPositive(Duration duration) {
        return duration != null && !duration.isZero() && !duration.isNegative();
    }

    @Data
    public static class CacheProperties {
        private Duration expiry = Duration.ZERO;
        private Duration localExpiry;
        private Long maximumSize;
    }

    @Data
    public static class FallbackProperties {
        private boolean enabled = true;
        private Duration redisDefaultTtl = Duration.ofMinutes(10);
        private Duration localDefaultTtl = Duration.ofSeconds(30);
        private long maximumSize = 10_000;
        private boolean recordStats = true;
        private boolean clearOnRecovery = true;
        private CircuitBreakerProperties circuitBreaker = new CircuitBreakerProperties();
    }

    @Data
    public static class CircuitBreakerProperties {
        private int slidingWindowSize = 3;
        private int minimumNumberOfCalls = 3;
        private float failureRateThreshold = 100.0f;
        private Duration waitDurationInOpenState = Duration.ofSeconds(15);
        private int permittedCallsInHalfOpenState = 1;
    }
}
