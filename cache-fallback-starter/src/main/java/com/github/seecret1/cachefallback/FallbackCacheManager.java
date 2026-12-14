package com.github.seecret1.cachefallback;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

final class FallbackCacheManager implements CacheManager {

    private final CacheManager redisCacheManager;

    private final CacheManager localCacheManager;

    private final RedisCircuitExecutor circuitExecutor;

    private final ConcurrentMap<String, Cache> caches = new ConcurrentHashMap<>();

    FallbackCacheManager(
            CacheManager redisCacheManager,
            CacheManager localCacheManager,
            RedisCircuitExecutor circuitExecutor,
            Collection<String> cacheNames
    ) {
        this.redisCacheManager = redisCacheManager;
        this.localCacheManager = localCacheManager;
        this.circuitExecutor = circuitExecutor;
        cacheNames.forEach(this::getCache);
    }

    @Override
    public Cache getCache(String name) {
        return caches.computeIfAbsent(name, this::createCache);
    }

    @Override
    public Collection<String> getCacheNames() {
        Set<String> names = new LinkedHashSet<>(redisCacheManager.getCacheNames());
        names.addAll(localCacheManager.getCacheNames());
        return Collections.unmodifiableSet(names);
    }

    private Cache createCache(String name) {
        Cache redis = redisCacheManager.getCache(name);
        Cache local = localCacheManager.getCache(name);
        if (redis == null || local == null) {
            throw new IllegalStateException("Cache is not configured in both backends: " + name);
        }
        return new RedisCaffeineCache(name, redis, local, circuitExecutor);
    }
}
