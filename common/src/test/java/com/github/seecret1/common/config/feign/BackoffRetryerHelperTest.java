package com.github.seecret1.common.config.feign;

import feign.Request;
import feign.RetryableException;
import feign.Retryer;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

class BackoffRetryerHelperTest {

    @Test
    void stopsAfterConfiguredNumberOfAttempts() {
        Retryer retryer = new BackoffRetryerHelper(
                Duration.ofMillis(1),
                Duration.ofMillis(1),
                3
        );
        RetryableException exception = retryableException();

        assertThatCode(() -> retryer.continueOrPropagate(exception)).doesNotThrowAnyException();
        assertThatCode(() -> retryer.continueOrPropagate(exception)).doesNotThrowAnyException();
        assertThatThrownBy(() -> retryer.continueOrPropagate(exception)).isSameAs(exception);
    }

    @Test
    void cloneHasIndependentAttemptCounter() {
        Retryer retryer = new BackoffRetryerHelper(
                Duration.ofMillis(1),
                Duration.ofMillis(1),
                2
        );
        RetryableException exception = retryableException();

        retryer.continueOrPropagate(exception);
        Retryer clone = retryer.clone();

        assertThatCode(() -> clone.continueOrPropagate(exception)).doesNotThrowAnyException();
    }

    private static RetryableException retryableException() {
        Request request = Request.create(
                Request.HttpMethod.GET,
                "http://localhost/test",
                Map.of(),
                null,
                StandardCharsets.UTF_8
        );
        return new RetryableException(
                503,
                "Service unavailable",
                Request.HttpMethod.GET,
                (Long) null,
                request
        );
    }
}
