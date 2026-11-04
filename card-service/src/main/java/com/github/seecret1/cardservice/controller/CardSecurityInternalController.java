package com.github.seecret1.cardservice.controller;

import com.github.seecret1.cardservice.dto.security.*;
import com.github.seecret1.cardservice.service.CardSecurityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/internal/cards/authorizations")
public class CardSecurityInternalController {

    private final CardSecurityService cardSecurityService;

    @PostMapping("/consume")
    public ConsumedCardAuthorizationResponse consume(
            @RequestHeader("X-Internal-Api-Key") String apiKey,
            @Valid @RequestBody ConsumeCardAuthorizationRequest request
    ) {
        return cardSecurityService.consume(apiKey, request);
    }
}
