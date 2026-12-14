package com.github.seecret1.cachefallback;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.concurrent.ConcurrentMapCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.data.redis.RedisConnectionFailureException;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RedisCaffeineCacheTest {

    @Test
    void readsLocalCacheWhenRedisFails() {
        FailingCache redis = new FailingCache("test");
        ConcurrentMapCache local = new ConcurrentMapCache("test");
        local.put("key", "local-value");

        CircuitBreaker circuitBreaker = circuitBreaker();
        RedisCaffeineCache cache = cache(redis, local, circuitBreaker, false);

        assertThat(cache.get("key", String.class)).isEqualTo("local-value");
        assertThat(circuitBreaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
    }

    @Test
    void writesLocalCacheWhenRedisFails() {
        FailingCache redis = new FailingCache("test");
        ConcurrentMapCache local = new ConcurrentMapCache("test");

        RedisCaffeineCache cache = cache(redis, local, circuitBreaker(), false);
        cache.put("key", "value");

        assertThat(local.get("key", String.class)).isEqualTo("value");
    }

    @Test
    void clearsStaleCachesBeforeClosingHalfOpenCircuit() {
        FailingCache redis = new FailingCache("test");
        ConcurrentMapCache local = new ConcurrentMapCache("test");
        CircuitBreaker circuitBreaker = circuitBreaker();
        RedisCaffeineCache cache = cache(redis, local, circuitBreaker, true);

        local.put("key", "local-stale");
        assertThat(cache.get("key", String.class)).isEqualTo("local-stale");
        assertThat(circuitBreaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);

        redis.setAvailable(true);
        redis.put("key", "redis-stale");
        circuitBreaker.transitionToHalfOpenState();

        assertThat(cache.get("key")).isNull();
        assertThat(local.get("key")).isNull();
        assertThat(redis.get("key")).isNull();
        assertThat(circuitBreaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    @Test
    void removesValuesFromBothCaches() {
        FailingCache redis = new FailingCache("test");
        redis.setAvailable(true);
        ConcurrentMapCache local = new ConcurrentMapCache("test");
        RedisCaffeineCache cache = cache(redis, local, circuitBreaker(), false);

        redis.put("key", "redis-value");
        local.put("key", "local-value");

        assertThat(cache.evictIfPresent("key")).isTrue();
        assertThat(redis.get("key")).isNull();
        assertThat(local.get("key")).isNull();

        redis.put("another-key", "redis-value");
        local.put("another-key", "local-value");

        assertThat(cache.invalidate()).isTrue();
        assertThat(redis.get("another-key")).isNull();
        assertThat(local.get("another-key")).isNull();
    }

    private static RedisCaffeineCache cache(
            Cache redis,
            Cache local,
            CircuitBreaker circuitBreaker,
            boolean clearOnRecovery
    ) {
        SimpleCacheManager redisManager = manager(redis);
        SimpleCacheManager localManager = manager(local);
        CacheRecoveryCoordinator recovery = new CacheRecoveryCoordinator(
                redisManager, localManager, clearOnRecovery);
        RedisCircuitExecutor executor = new RedisCircuitExecutor(circuitBreaker, recovery);
        return new RedisCaffeineCache("test", redis, local, executor);
    }

    private static SimpleCacheManager manager(Cache cache) {
        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(List.of(cache));
        manager.initializeCaches();
        return manager;
    }

    private static CircuitBreaker circuitBreaker() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowSize(1)
                .minimumNumberOfCalls(1)
                .failureRateThreshold(100)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .permittedNumberOfCallsInHalfOpenState(1)
                .recordException(RedisFailureDetector::isRedisUnavailable)
                .build();
        return CircuitBreaker.of("redis-cache-test", config);
    }

    private static final class FailingCache extends ConcurrentMapCache {

        private boolean available;

        private FailingCache(String name) {
            super(name);
        }

        void setAvailable(boolean available) {
            this.available = available;
        }

        @Override
        public ValueWrapper get(Object key) {
            requireAvailable();
            return super.get(key);
        }

        @Override
        public void put(Object key, Object value) {
            requireAvailable();
            super.put(key, value);
        }

        @Override
        public void evict(Object key) {
            requireAvailable();
            super.evict(key);
        }

        @Override
        public void clear() {
            requireAvailable();
            super.clear();
        }

        private void requireAvailable() {
            if (!available) {
                throw new RedisConnectionFailureException("Redis unavailable");
            }
        }
    }
}
