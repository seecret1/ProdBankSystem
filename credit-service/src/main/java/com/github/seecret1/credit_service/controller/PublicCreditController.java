package com.github.seecret1.credit_service.controller;

import com.github.seecret1.credit_service.dto.request.CreditCreateRequest;
import com.github.seecret1.credit_service.dto.response.CreditResponse;
import com.github.seecret1.credit_service.service.CreditService;
import com.github.seecret1.jwt_common.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/public/credits")
public class PublicCreditController {
    private final CreditService creditService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ROLE_USER', 'ROLE_ADMIN', 'ROLE_MANAGER')")
    public CreditResponse create(@AuthenticationPrincipal UserPrincipal principal,
                                 @Valid @RequestBody CreditCreateRequest request) {
        return creditService.create(request, principal.getUserId());
    }
}
