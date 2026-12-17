package com.github.seecret1.common.config.feign;

import feign.Client;
import feign.Request;
import feign.Response;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public final class FeignOperationMetrics implements Client {

    private final String sourceService;

    private final String destinationService;

    private final Client client;

    private final MeterRegistry registry;

    private final Counter summaryCounter;

    private final Counter successCounter;

    private final Counter errorCounter;

    public FeignOperationMetrics(
            Client client,
            MeterRegistry registry,
            String sourceService,
            String destinationService
    ) {
        this.client = client;
        this.registry = registry;
        this.sourceService = sourceService;
        this.destinationService = destinationService;
        this.summaryCounter = Counter.builder("bank.feign.http.summary")
                .description("Number of all Feign HTTP requests")
                .register(registry);
        this.successCounter = Counter.builder("bank.feign.http.success")
                .description("Number of successful Feign HTTP requests")
                .register(registry);
        this.errorCounter = Counter.builder("bank.feign.http.error")
                .description("Number of failed Feign HTTP requests")
                .register(registry);
    }

    @Override
    public Response execute(Request request, Request.Options options) throws IOException {
        long startedAt = System.nanoTime();
        String outcome = "error";

        try {
            Response response = client.execute(request, options);
            outcome = (response.status() / 100) + "xx";
            if (response.status() >= 200 && response.status() < 400) {
                successCounter.increment();
            }
            if (response.status() >= 400) {
                errorCounter.increment();
            }
            summaryCounter.increment();
            return response;
        } catch (Exception e) {
            log.error("Error occurred while executing Feign request", e);
            errorCounter.increment();
            throw e;
        } finally {
            if ("success".equals(outcome)) {
                successCounter.increment();
            }
            record(request, outcome, System.nanoTime() - startedAt);
        }
    }

    private void record(Request request, String outcome, long durationNanos) {
        try {
            registry.timer(
                    "bank.feign.http.duration.sourceService." + sourceService + ".destinationService." + destinationService,
                    "method", request.httpMethod().name(),
                    "outcome", outcome,
                    "sourceService", sourceService,
                    "destinationService", destinationService
            ).record(durationNanos, TimeUnit.NANOSECONDS);
        } catch (RuntimeException exception) {
            log.debug("Could not record Feign HTTP metrics", exception);
        }
    }
}
