package com.github.seecret1.cachefallback;

import org.springframework.cache.Cache;
import org.springframework.lang.Nullable;

import java.util.concurrent.Callable;

final class RedisCaffeineCache implements Cache {

    private final String name;
    private final Cache redis;
    private final Cache local;
    private final RedisCircuitExecutor circuitExecutor;

    RedisCaffeineCache(
            String name,
            Cache redis,
            Cache local,
            RedisCircuitExecutor circuitExecutor
    ) {
        this.name = name;
        this.redis = redis;
        this.local = local;
        this.circuitExecutor = circuitExecutor;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Object getNativeCache() {
        return new CacheBackends(redis.getNativeCache(), local.getNativeCache());
    }

    @Override
    @Nullable
    public ValueWrapper get(Object key) {
        return circuitExecutor.execute(
                () -> {
                    ValueWrapper redisValue = redis.get(key);
                    if (redisValue == null) {
                        local.evict(key);
                        return null;
                    }
                    Object value = redisValue.get();
                    if (value != null) {
                        local.put(key, value);
                    }
                    return redisValue;
                },
                () -> local.get(key)
        );
    }

    @Override
    @Nullable
    public <T> T get(Object key, @Nullable Class<T> type) {
        ValueWrapper wrapper = get(key);
        if (wrapper == null || wrapper.get() == null) {
            return null;
        }

        Object value = wrapper.get();
        if (type != null && !type.isInstance(value)) {
            throw new IllegalStateException(
                    "Cached value for key '%s' is not of required type %s"
                            .formatted(key, type.getName())
            );
        }

        @SuppressWarnings("unchecked")
        T castValue = (T) value;
        return castValue;
    }

    @Override
    public <T> T get(Object key, Callable<T> valueLoader) {
        ValueWrapper existing = get(key);
        if (existing != null) {
            @SuppressWarnings("unchecked")
            T value = (T) existing.get();
            return value;
        }

        T loaded = local.get(key, valueLoader);
        if (loaded != null) {
            putInRedis(key, loaded);
        }
        return loaded;
    }

    @Override
    public void put(Object key, @Nullable Object value) {
        if (value == null) {
            return;
        }
        local.put(key, value);
        putInRedis(key, value);
    }

    @Override
    @Nullable
    public ValueWrapper putIfAbsent(Object key, @Nullable Object value) {
        if (value == null) {
            return null;
        }

        return circuitExecutor.execute(
                () -> {
                    ValueWrapper previous = redis.putIfAbsent(key, value);
                    local.put(key, previous == null ? value : previous.get());
                    return previous;
                },
                () -> local.putIfAbsent(key, value)
        );
    }

    @Override
    public void evict(Object key) {
        local.evict(key);
        circuitExecutor.execute(() -> redis.evict(key), () -> { });
    }

    @Override
    public boolean evictIfPresent(Object key) {
        boolean localRemoved = local.evictIfPresent(key);
        boolean redisRemoved = circuitExecutor.execute(
                () -> redis.evictIfPresent(key),
                () -> false
        );
        return localRemoved || redisRemoved;
    }

    @Override
    public void clear() {
        local.clear();
        circuitExecutor.execute(redis::clear, () -> { });
    }

    @Override
    public boolean invalidate() {
        boolean localInvalidated = local.invalidate();
        boolean redisInvalidated = circuitExecutor.execute(
                redis::invalidate,
                () -> false
        );
        return localInvalidated || redisInvalidated;
    }

    private void putInRedis(Object key, Object value) {
        circuitExecutor.execute(() -> redis.put(key, value), () -> { });
    }

    record CacheBackends(Object redis, Object local) {
    }
}
