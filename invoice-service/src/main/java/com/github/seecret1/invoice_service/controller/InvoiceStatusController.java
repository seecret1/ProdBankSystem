package com.github.seecret1.invoice_service.controller;

import com.github.seecret1.invoice_service.dto.response.InvoiceResponse;
import com.github.seecret1.invoice_service.entity.enums.*;
import com.github.seecret1.invoice_service.service.InvoiceStatusService;
import com.github.seecret1.jwt_common.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/invoices")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ROLE_USER', 'ROLE_ADMIN', 'ROLE_MANAGER')")
public class InvoiceStatusController {

    private final InvoiceStatusService service;

    @PatchMapping("/{id}/block")
    public InvoiceResponse block(
            @PathVariable String id,
            @RequestParam InvoiceType type,
            @AuthenticationPrincipal UserPrincipal principal,
            Authentication authentication
    ) {
        return service.restrict(id, type, InvoiceStatus.BLOCKED, principal.getUserId(), isAdmin(authentication));
    }

    @PatchMapping("/{id}/freeze")
    public InvoiceResponse freeze(
            @PathVariable String id,
            @RequestParam InvoiceType type,
            @AuthenticationPrincipal UserPrincipal principal,
            Authentication authentication
    ) {
        return service.restrict(id, type, InvoiceStatus.FREEZE, principal.getUserId(), isAdmin(authentication));
    }

    @PatchMapping("/{id}/unblock")
    public InvoiceResponse unblock(
            @PathVariable String id,
            @RequestParam InvoiceType type,
            @AuthenticationPrincipal UserPrincipal principal,
            Authentication authentication
    ) {
        return service.restore(id, type, InvoiceStatus.BLOCKED, principal.getUserId(), isAdmin(authentication));
    }

    @PatchMapping("/{id}/unfreeze")
    public InvoiceResponse unfreeze(
            @PathVariable String id,
            @RequestParam InvoiceType type,
            @AuthenticationPrincipal UserPrincipal principal,
            Authentication authentication
    ) {
        return service.restore(id, type, InvoiceStatus.FREEZE, principal.getUserId(), isAdmin(authentication));
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}
