package com.github.seecret1.cachefallback;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import lombok.RequiredArgsConstructor;

import java.util.function.Supplier;

@RequiredArgsConstructor
final class RedisCircuitExecutor {

    private final CircuitBreaker circuitBreaker;

    private final CacheRecoveryCoordinator recoveryCoordinator;

    <T> T execute(Supplier<T> redisOperation, Supplier<T> fallback) {
        try {
            return circuitBreaker.executeSupplier(() -> {
                if (circuitBreaker.getState() == CircuitBreaker.State.HALF_OPEN) {
                    recoveryCoordinator.recoverIfRequired();
                }
                return redisOperation.get();
            });
        } catch (CallNotPermittedException exception) {
            return fallback.get();
        } catch (RuntimeException exception) {
            if (RedisFailureDetector.isRedisUnavailable(exception)) {
                return fallback.get();
            }
            throw exception;
        }
    }

    void execute(Runnable redisOperation, Runnable fallback) {
        execute(() -> {
            redisOperation.run();
            return null;
        }, () -> {
            fallback.run();
            return null;
        });
    }
}
