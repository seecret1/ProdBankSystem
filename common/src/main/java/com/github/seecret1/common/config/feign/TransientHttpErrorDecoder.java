package com.github.seecret1.common.config.feign;

import feign.Request;
import feign.Response;
import feign.RetryableException;
import feign.codec.ErrorDecoder;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collection;
import java.util.Set;

public final class TransientHttpErrorDecoder implements ErrorDecoder {

    private static final Set<Integer> RETRYABLE_STATUSES = Set.of(408, 429, 502, 503, 504);

    private final ErrorDecoder delegate = new ErrorDecoder.Default();

    @Override
    public Exception decode(String methodKey, Response response) {
        Request request = response.request();
        if (request != null
                && request.httpMethod() == Request.HttpMethod.GET
                && RETRYABLE_STATUSES.contains(response.status())) {
            return new RetryableException(
                    response.status(),
                    response.reason(),
                    request.httpMethod(),
                    retryAfter(response),
                    request
            );
        }
        return delegate.decode(methodKey, response);
    }

    private static Long retryAfter(Response response) {
        return response.headers().entrySet().stream()
                .filter(entry -> "Retry-After".equalsIgnoreCase(entry.getKey()))
                .map(java.util.Map.Entry::getValue)
                .flatMap(Collection::stream)
                .findFirst()
                .map(TransientHttpErrorDecoder::parseRetryAfter)
                .orElse(null);
    }

    private static Long parseRetryAfter(String value) {
        try {
            long delaySeconds = Long.parseLong(value.trim());
            return System.currentTimeMillis() + Math.max(0, delaySeconds) * 1_000;
        } catch (NumberFormatException ignored) {
            try {
                return ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME)
                        .toInstant()
                        .toEpochMilli();
            } catch (DateTimeParseException invalidDate) {
                return null;
            }
        }
    }
}
