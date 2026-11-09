package com.github.seecret1.common.config.feign;

import feign.FeignException;
import feign.Request;
import feign.Response;
import feign.RetryableException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class TransientHttpErrorDecoderTest {

    private final TransientHttpErrorDecoder decoder = new TransientHttpErrorDecoder();

    @Test
    void retriesTransientStatusForGetRequest() {
        Exception exception = decoder.decode("Client#get", response(Request.HttpMethod.GET, 503, Map.of()));

        assertThat(exception).isInstanceOf(RetryableException.class);
    }

    @Test
    void readsRetryAfterHeader() {
        long beforeDecode = System.currentTimeMillis();

        Exception exception = decoder.decode(
                "Client#get",
                response(Request.HttpMethod.GET, 429, Map.of("Retry-After", List.of("2")))
        );

        assertThat(exception).isInstanceOf(RetryableException.class);
        assertThat(((RetryableException) exception).retryAfter())
                .isBetween(beforeDecode + 1_900, beforeDecode + 2_100);
    }

    @Test
    void doesNotRetryClientErrors() {
        Exception exception = decoder.decode("Client#get", response(Request.HttpMethod.GET, 400, Map.of()));

        assertThat(exception)
                .isInstanceOf(FeignException.class)
                .isNotInstanceOf(RetryableException.class);
    }

    @Test
    void doesNotRetryPostRequests() {
        Exception exception = decoder.decode("Client#post", response(Request.HttpMethod.POST, 503, Map.of()));

        assertThat(exception)
                .isInstanceOf(FeignException.class)
                .isNotInstanceOf(RetryableException.class);
    }

    private static Response response(
            Request.HttpMethod method,
            int status,
            Map<String, java.util.Collection<String>> headers
    ) {
        Request request = Request.create(
                method,
                "http://localhost/test",
                Map.of(),
                null,
                StandardCharsets.UTF_8
        );
        return Response.builder()
                .status(status)
                .reason("Test response")
                .headers(headers)
                .request(request)
                .build();
    }
}
