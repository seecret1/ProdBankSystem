package com.github.seecret1.payment_service.controller;

import com.github.seecret1.jwt_common.security.UserPrincipal;
import com.github.seecret1.payment_service.dto.security.PaymentSecuritySettingsRequest;
import com.github.seecret1.payment_service.dto.security.PaymentSecuritySettingsResponse;
import com.github.seecret1.payment_service.service.PaymentSecuritySettingsService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequestMapping("/api/v1/public/payments/security-settings")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ROLE_USER', 'ROLE_ADMIN', 'ROLE_MANAGER')")
@Tag(name = "Security Payment API", description = "API for create payment")
public class SecuritySettingController {

    private final PaymentSecuritySettingsService securitySettingsService;

    @GetMapping
    public PaymentSecuritySettingsResponse getSecuritySettings(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return securitySettingsService.findByUserId(principal.getUserId());
    }

    @PatchMapping
    public PaymentSecuritySettingsResponse updateSecuritySettings(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody PaymentSecuritySettingsRequest request
    ) {
        return securitySettingsService.update(principal.getUserId(), request);
    }
}
