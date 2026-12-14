package com.github.seecret1.invoice_service.service.impl;

import com.github.seecret1.invoice_service.dto.recipient.PrimaryInvoiceResponse;
import com.github.seecret1.invoice_service.entity.enums.InvoiceStatus;
import com.github.seecret1.invoice_service.repository.InvoiceRepository;
import com.github.seecret1.invoice_service.service.RecipientInvoiceService;
import com.github.seecret1.invoice_service.service.RecipientInvoiceEventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class RecipientInvoiceServiceImpl implements RecipientInvoiceService {

    private final InvoiceRepository invoiceRepository;

    private final RecipientInvoiceEventService recipientInvoiceEventService;

    @Override
    @Transactional
    @CacheEvict(value = {
            "invoiceView", "invoiceHistory", "cardInvoiceById", "cardInvoiceAll"
    }, allEntries = true)
    public PrimaryInvoiceResponse setPrimary(String invoiceId) {
        log.info("Setting primary invoice: invoiceId={}", invoiceId);
        var requestedInvoice = invoiceRepository.findByIdNotDeleted(invoiceId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invoice not found by id: " + invoiceId
                ));
        var invoices = invoiceRepository.findCardInvoicesForPrimaryUpdate(
                requestedInvoice.getUserId(), requestedInvoice.getCurrency());

        var invoice = invoices.stream()
                .filter(candidate -> candidate.getId().equals(invoiceId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invoice not found by id: " + invoiceId
                ));

        if (invoice.getStatus() != InvoiceStatus.ACTIVE) {
            throw new IllegalArgumentException("Only an active card invoice can be primary");
        }

        invoices.forEach(candidate -> candidate.setPrimaryAccount(false));
        invoiceRepository.flush();
        invoice.setPrimaryAccount(true);
        recipientInvoiceEventService.enqueue(invoice, true);
        log.info("Primary invoice updated: invoiceId={}, userId={}, currency={}",
                invoiceId, invoice.getUserId(), invoice.getCurrency());
        return new PrimaryInvoiceResponse(invoiceId);
    }

}
