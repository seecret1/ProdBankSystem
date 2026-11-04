package com.github.seecret1.payment_service.client;

import com.github.seecret1.payment_service.config.CardSecurityFeignConfig;
import com.github.seecret1.payment_service.dto.card.*;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "card-service", configuration = CardSecurityFeignConfig.class)
public interface CardSecurityClient {

    @PostMapping("/api/v1/internal/cards/authorizations/consume")
    ConsumedCardAuthorizationResponse consume(@RequestBody ConsumeCardAuthorizationRequest request);
}
