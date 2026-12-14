package com.github.seecret1.cachefallback;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@RequiredArgsConstructor
final class CacheRecoveryCoordinator {

    private final CacheManager redisCacheManager;

    private final CacheManager localCacheManager;

    private final boolean clearOnRecovery;

    private final AtomicBoolean recoveryInProgress = new AtomicBoolean();

    void recoverIfRequired() {
        if (!clearOnRecovery || !recoveryInProgress.compareAndSet(false, true)) {
            return;
        }

        try {
            Set<String> cacheNames = new LinkedHashSet<>(redisCacheManager.getCacheNames());
            cacheNames.addAll(localCacheManager.getCacheNames());

            for (String cacheName : cacheNames) {
                Cache local = localCacheManager.getCache(cacheName);
                if (local != null) {
                    local.clear();
                }

                Cache redis = redisCacheManager.getCache(cacheName);
                if (redis != null) {
                    redis.clear();
                }
            }
            log.info("Redis recovered; cleared {} Redis and local cache regions", cacheNames.size());
        } finally {
            recoveryInProgress.set(false);
        }
    }
}
