package com.github.seecret1.invoice_service.service.impl;

import com.github.seecret1.invoice_service.dto.response.InvoiceResponse;
import com.github.seecret1.invoice_service.entity.CardInvoice;
import com.github.seecret1.invoice_service.entity.CreditInvoice;
import com.github.seecret1.invoice_service.entity.Invoice;
import com.github.seecret1.invoice_service.entity.enums.InvoiceStatus;
import com.github.seecret1.invoice_service.entity.enums.InvoiceType;
import com.github.seecret1.invoice_service.mapper.InvoiceActionMapper;
import com.github.seecret1.invoice_service.mapper.InvoiceMapper;
import com.github.seecret1.invoice_service.repository.InvoiceActionRepository;
import com.github.seecret1.invoice_service.repository.InvoiceRepository;
import com.github.seecret1.invoice_service.service.InvoiceStatusService;
import com.github.seecret1.invoice_service.service.InvoiceNotificationService;
import com.github.seecret1.invoice_service.service.RecipientInvoiceEventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceStatusServiceImpl implements InvoiceStatusService {

    private final InvoiceRepository invoiceRepository;
    private final InvoiceMapper mapper;
    private final InvoiceActionMapper invoiceActionMapper;
    private final InvoiceActionRepository actionRepository;
    private final RecipientInvoiceEventService recipientInvoiceEventService;
    private final InvoiceNotificationService invoiceNotificationService;

    @Override
    @Transactional
    @CacheEvict(value = {
            "invoiceView", "invoiceHistory", "cardInvoiceById", "cardInvoiceAll"
    }, allEntries = true)
    public InvoiceResponse restrict(String id, InvoiceType type, InvoiceStatus status) {
        log.info("Invoice restriction requested: invoiceId={}, type={}, targetStatus={}", id, type, status);

        if (status != InvoiceStatus.BLOCKED && status != InvoiceStatus.FREEZE) {
            log.warn("Unsupported invoice restriction status: invoiceId={}, targetStatus={}", id, status);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only BLOCKED and FREEZE are supported");
        }
        Invoice invoice = findInvoice(id, type);
        if (invoice.getStatus() == InvoiceStatus.BLOCKED && status == InvoiceStatus.FREEZE) {
            log.warn("Rejected invoice status transition: invoiceId={}, fromStatus={}, targetStatus={}",
                    id, invoice.getStatus(), status);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Blocked invoice cannot be frozen");
        }
        if (invoice.getStatus() != status) {
            InvoiceStatus previousStatus = invoice.getStatus();
            actionRepository.save(invoiceActionMapper.toAction(id, invoice.getUserId(), status.name(), previousStatus));
            invoice.setStatus(status);
            publishRecipientStateIfPrimary(invoice);
            invoiceNotificationService.sendStatusNotification(invoice, status.name());
            logAfterCommit(id, type, previousStatus, status, status.name());
        } else {
            log.info("Invoice restriction is already applied: invoiceId={}, status={}", id, status);
        }
        return toResponse(invoice);
    }

    @Override
    @Transactional
    @CacheEvict(value = {
            "invoiceView", "invoiceHistory", "cardInvoiceById", "cardInvoiceAll"
    }, allEntries = true)
    public InvoiceResponse restore(String id, InvoiceType type, InvoiceStatus restrictedStatus) {
        String action = restrictedStatus == InvoiceStatus.BLOCKED ? "UNBLOCK" : "UNFREEZE";
        log.info("Invoice restoration requested: invoiceId={}, type={}, action={}", id, type, action);

        if (restrictedStatus != InvoiceStatus.BLOCKED && restrictedStatus != InvoiceStatus.FREEZE) {
            log.warn("Unsupported invoice restoration source status: invoiceId={}, sourceStatus={}",
                    id, restrictedStatus);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only BLOCKED and FREEZE can be restored");
        }

        Invoice invoice = findInvoice(id, type);
        if (invoice.getStatus() == InvoiceStatus.ACTIVE) {
            log.info("Invoice is already active: invoiceId={}, action={}", id, action);
            return toResponse(invoice);
        }
        if (invoice.getStatus() != restrictedStatus) {
            log.warn("Rejected invoice restoration: invoiceId={}, currentStatus={}, requiredStatus={}, action={}",
                    id, invoice.getStatus(), restrictedStatus, action);
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    action + " is only available for an invoice in status " + restrictedStatus);
        }

        InvoiceStatus previousStatus = invoice.getStatus();
        actionRepository.save(invoiceActionMapper.toAction(id, invoice.getUserId(), action, previousStatus));
        invoice.setStatus(InvoiceStatus.ACTIVE);
        publishRecipientStateIfPrimary(invoice);
        invoiceNotificationService.sendStatusNotification(invoice, action);
        logAfterCommit(id, type, previousStatus, InvoiceStatus.ACTIVE, action);
        return toResponse(invoice);
    }

    private Invoice findInvoice(String id, InvoiceType type) {
        Invoice invoice = invoiceRepository.findByIdForUpdate(id)
                .orElseThrow(() -> notFound(id, type));
        if (Boolean.TRUE.equals(invoice.getDeleted())) {
            log.warn("Invoice status change rejected for deleted invoice: invoiceId={}, type={}", id, type);
            throw new ResponseStatusException(HttpStatus.GONE, "Invoice is deleted");
        }
        if (invoice.getInvoiceType() != type) {
            throw notFound(id, type);
        }
        return invoice;
    }

    private InvoiceResponse toResponse(Invoice invoice) {
        return invoice instanceof CardInvoice card
                ? mapper.toInvoiceResponse(card)
                : mapper.toInvoiceResponse((CreditInvoice) invoice);
    }

    private void publishRecipientStateIfPrimary(Invoice invoice) {
        if (invoice instanceof CardInvoice cardInvoice && cardInvoice.isPrimaryAccount()) {
            recipientInvoiceEventService.enqueue(cardInvoice, cardInvoice.getStatus() == InvoiceStatus.ACTIVE);
        }
    }

    private void logAfterCommit(
            String id,
            InvoiceType type,
            InvoiceStatus previousStatus,
            InvoiceStatus currentStatus,
            String action
    ) {
        Runnable message = () -> log.info(
                "Invoice status changed: invoiceId={}, type={}, action={}, previousStatus={}, currentStatus={}",
                id, type, action, previousStatus, currentStatus);

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    message.run();
                }
            });
        } else {
            message.run();
        }
    }

    private ResponseStatusException notFound(String id, InvoiceType type) {
        log.warn("Invoice not found for status change: invoiceId={}, type={}", id, type);
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found");
    }
}
