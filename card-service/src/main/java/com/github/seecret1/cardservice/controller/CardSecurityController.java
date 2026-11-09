package com.github.seecret1.cardservice.controller;

import com.github.seecret1.cardservice.aop.*;
import com.github.seecret1.cardservice.dto.security.*;
import com.github.seecret1.cardservice.service.CardSecurityService;
import com.github.seecret1.jwt_common.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/public/cards/{cardId}/security")
public class CardSecurityController {

    private final CardSecurityService cardSecurityService;

    @GetMapping
    @CardAccess(resource = CardResource.CARD_ID, mode = AccessMode.READ)
    @PreAuthorize("hasAnyRole('ROLE_USER', 'ROLE_ADMIN', 'ROLE_MANAGER')")
    public CardSecuritySettingsResponse getSettings(
            @PathVariable String cardId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return cardSecurityService.getSettings(cardId, principal.getUserId());
    }

    @PutMapping("/pin")
    @PreAuthorize("hasAnyRole('ROLE_USER', 'ROLE_ADMIN', 'ROLE_MANAGER')")
    public CardSecuritySettingsResponse setPin(
            @PathVariable String cardId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody SetCardPinRequest request
    ) {
        return cardSecurityService.setPin(cardId, principal.getUserId(), request.newPin());
    }

    @DeleteMapping("/pin")
    @PreAuthorize("hasAnyRole('ROLE_USER', 'ROLE_ADMIN', 'ROLE_MANAGER')")
    public CardSecuritySettingsResponse removePin(
            @PathVariable String cardId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return cardSecurityService.removePin(cardId, principal.getUserId());
    }

    @PatchMapping("/settings")
    @PreAuthorize("hasAnyRole('ROLE_USER', 'ROLE_ADMIN', 'ROLE_MANAGER')")
    public CardSecuritySettingsResponse updateSettings(
            @PathVariable String cardId,
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody CardSecuritySettingsRequest request
    ) {
        return cardSecurityService.updateSettings(cardId, principal.getUserId(), request);
    }

    @PostMapping("/authorizations")
    @VerifyCardOperationPin
    @PreAuthorize("hasAnyRole('ROLE_USER', 'ROLE_ADMIN', 'ROLE_MANAGER')")
    public ResponseEntity<CardAuthorizationResponse> authorize(
            @PathVariable String cardId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CardAuthorizationRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(cardSecurityService.authorize(cardId, principal.getUserId(), request));
    }
}
