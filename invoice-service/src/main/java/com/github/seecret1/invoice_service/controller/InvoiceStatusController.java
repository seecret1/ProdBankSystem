package com.github.seecret1.invoice_service.controller;

import com.github.seecret1.invoice_service.aop.AccessMode;
import com.github.seecret1.invoice_service.aop.InvoiceAccess;
import com.github.seecret1.invoice_service.dto.response.InvoiceResponse;
import com.github.seecret1.invoice_service.entity.enums.*;
import com.github.seecret1.invoice_service.service.InvoiceStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/invoices")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ROLE_USER', 'ROLE_ADMIN', 'ROLE_MANAGER')")
public class InvoiceStatusController {

    private final InvoiceStatusService service;

    @PatchMapping("/{id}/block")
    @InvoiceAccess(mode = AccessMode.WRITE)
    public InvoiceResponse block(
            @PathVariable String id,
            @RequestParam InvoiceType type
    ) {
        return service.restrict(id, type, InvoiceStatus.BLOCKED);
    }

    @PatchMapping("/{id}/freeze")
    @InvoiceAccess(mode = AccessMode.WRITE)
    public InvoiceResponse freeze(
            @PathVariable String id,
            @RequestParam InvoiceType type
    ) {
        return service.restrict(id, type, InvoiceStatus.FREEZE);
    }

    @PatchMapping("/{id}/unblock")
    @InvoiceAccess(mode = AccessMode.WRITE)
    public InvoiceResponse unblock(
            @PathVariable String id,
            @RequestParam InvoiceType type
    ) {
        return service.restore(id, type, InvoiceStatus.BLOCKED);
    }

    @PatchMapping("/{id}/unfreeze")
    @InvoiceAccess(mode = AccessMode.WRITE)
    public InvoiceResponse unfreeze(
            @PathVariable String id,
            @RequestParam InvoiceType type
    ) {
        return service.restore(id, type, InvoiceStatus.FREEZE);
    }
}
