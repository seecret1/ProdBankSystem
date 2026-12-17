package com.github.seecret1.cardservice.metric.rest;

import com.github.seecret1.cardservice.client.UserServiceClient;
import com.github.seecret1.cardservice.dto.user.UserResponse;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Primary
@Component
public class FeignClientDecorator implements UserServiceClient {

    private final UserServiceClient userServiceClient;

    private final MeterRegistry registry;

    private final Timer successTimer;

    private final Timer errorTimer;

    public FeignClientDecorator(
            UserServiceClient userServiceClient,
            MeterRegistry registry
    ) {
        this.userServiceClient = userServiceClient;
        this.registry = registry;
        this.successTimer = registerTimer("success");
        this.errorTimer = registerTimer("error");
    }

    @Override
    public UserResponse findUserById(String id) {
        Timer.Sample sample = Timer.start(registry);
        Timer resultTimer = errorTimer;

        try {
            UserResponse response = userServiceClient.findUserById(id);
            resultTimer = successTimer;
            return response;
        } finally {
            sample.stop(resultTimer);
        }
    }

    private Timer registerTimer(String outcome) {
        return registry.timer(
                "bank.card.feign.operation.duration",
                "client", "user-service",
                "operation", "findUserById",
                "outcome", outcome
        );
    }
}
