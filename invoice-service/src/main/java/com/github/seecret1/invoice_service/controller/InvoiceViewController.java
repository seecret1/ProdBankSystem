package com.github.seecret1.invoice_service.controller;

import com.github.seecret1.invoice_service.aop.AccessMode;
import com.github.seecret1.invoice_service.aop.InvoiceAccess;
import com.github.seecret1.invoice_service.dto.History;
import com.github.seecret1.invoice_service.dto.response.InvoiceResponse;
import com.github.seecret1.invoice_service.entity.enums.InvoiceType;
import com.github.seecret1.invoice_service.service.InvoiceViewService;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/public/invoices")
@PreAuthorize("hasAnyRole('ROLE_USER', 'ROLE_ADMIN', 'ROLE_MANAGER')")
public class InvoiceViewController {

    private final InvoiceViewService service;

    @GetMapping("/{id}")
    @InvoiceAccess(mode = AccessMode.READ)
    public InvoiceResponse get(
            @PathVariable String id,
            @RequestParam InvoiceType type
    ) {
        return service.get(id, type);
    }

    @GetMapping("/{id}/history")
    @InvoiceAccess(mode = AccessMode.READ)
    public History history(
            @PathVariable String id,
            @RequestParam InvoiceType type,
            @RequestParam(defaultValue = "0") @Min(0) int page
    ) {
        return service.history(id, type, page);
    }
}
