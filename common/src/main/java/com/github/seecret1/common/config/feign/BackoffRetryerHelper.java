package com.github.seecret1.common.config.feign;

import feign.RetryableException;
import feign.Retryer;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

public final class BackoffRetryerHelper implements Retryer {

    private final long initialDelayMillis;
    private final long maxDelayMillis;
    private final int maxAttempts;

    private int attempt = 1;

    public BackoffRetryerHelper(FeignRetryProperties properties) {
        this(
                properties.getInitialDelay(),
                properties.getMaxDelay(),
                properties.getMaxAttempts()
        );
    }

    public BackoffRetryerHelper(
            Duration initialDelay,
            Duration maxDelay,
            int maxAttempts
    ) {
        this.initialDelayMillis = requirePositive(initialDelay, "initialDelay");
        this.maxDelayMillis = requirePositive(maxDelay, "maxDelay");
        if (maxDelayMillis < initialDelayMillis) {
            throw new IllegalArgumentException("maxDelay must not be less than initialDelay");
        }
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be at least 1");
        }
        this.maxAttempts = maxAttempts;
    }

    @Override
    public void continueOrPropagate(RetryableException exception) {
        if (attempt++ >= maxAttempts) {
            throw exception;
        }

        long delayMillis = retryAfterDelay(exception);
        if (delayMillis < 0) {
            long exponentialDelay = exponentialDelay();
            delayMillis = ThreadLocalRandom.current().nextLong(exponentialDelay + 1);
        }

        if (delayMillis == 0) {
            return;
        }

        try {
            Thread.sleep(delayMillis);
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            throw exception;
        }
    }

    @Override
    public Retryer clone() {
        return new BackoffRetryerHelper(
                Duration.ofMillis(initialDelayMillis),
                Duration.ofMillis(maxDelayMillis),
                maxAttempts
        );
    }

    private long retryAfterDelay(RetryableException exception) {
        if (exception.retryAfter() == null) {
            return -1;
        }
        return Math.max(0, Math.min(
                maxDelayMillis,
                exception.retryAfter() - System.currentTimeMillis()
        ));
    }

    private long exponentialDelay() {
        int exponent = Math.min(attempt - 2, 62);
        long multiplier = 1L << exponent;
        if (initialDelayMillis > Long.MAX_VALUE / multiplier) {
            return maxDelayMillis;
        }
        return Math.min(maxDelayMillis, initialDelayMillis * multiplier);
    }

    private static long requirePositive(Duration duration, String name) {
        if (duration == null || duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException(name + " must be positive");
        }
        long millis = duration.toMillis();
        if (millis == 0) {
            throw new IllegalArgumentException(name + " must be at least 1 millisecond");
        }
        return millis;
    }
}
