package com.github.seecret1.invoice_service.controller;

import com.github.seecret1.invoice_service.aop.AccessMode;
import com.github.seecret1.invoice_service.aop.InvoiceAccess;
import com.github.seecret1.invoice_service.dto.recipient.PrimaryInvoiceResponse;
import com.github.seecret1.invoice_service.service.RecipientInvoiceService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/invoices")
public class PrimaryInvoiceController {

    private final RecipientInvoiceService recipientInvoiceService;

    @PutMapping("/{id}/primary")
    @PreAuthorize("hasAnyRole('ROLE_USER', 'ROLE_ADMIN')")
    @InvoiceAccess(mode = AccessMode.WRITE)
    public PrimaryInvoiceResponse setPrimary(@PathVariable String id) {
        return recipientInvoiceService.setPrimary(id);
    }
}
