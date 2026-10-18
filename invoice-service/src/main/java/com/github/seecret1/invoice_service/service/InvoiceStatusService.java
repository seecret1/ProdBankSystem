package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.dto.response.InvoiceResponse;
import com.github.seecret1.invoice_service.entity.*;
import com.github.seecret1.invoice_service.entity.enums.*;
import com.github.seecret1.invoice_service.mapper.InvoiceMapper;
import com.github.seecret1.invoice_service.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceStatusService {

    private final CardInvoiceRepository cardRepository;

    private final CreditInvoiceRepository creditRepository;

    private final InvoiceMapper mapper;

    private final InvoiceActionRepository actionRepository;

    @Transactional
    public InvoiceResponse restrict(String id, InvoiceType type, InvoiceStatus status, String actorId, boolean admin) {
        log.info("Invoice restriction requested: invoiceId={}, type={}, targetStatus={}, actorId={}, admin={}",
                id, type, status, actorId, admin);

        if (status != InvoiceStatus.BLOCKED && status != InvoiceStatus.FREEZE) {
            log.warn("Unsupported invoice restriction status: invoiceId={}, targetStatus={}", id, status);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only BLOCKED and FREEZE are supported");
        }
        BaseInvoiceEntity invoice = findAccessibleInvoice(id, type, actorId, admin);
        if (invoice.getStatus() == InvoiceStatus.BLOCKED && status == InvoiceStatus.FREEZE) {
            log.warn("Rejected invoice status transition: invoiceId={}, fromStatus={}, targetStatus={}",
                    id, invoice.getStatus(), status);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Blocked invoice cannot be frozen");
        }
        if (invoice.getStatus() != status) {
            InvoiceStatus previousStatus = invoice.getStatus();
            actionRepository.save(InvoiceAction.builder().invoiceId(id).userId(invoice.getUserId())
                    .action(status.name()).previousStatus(previousStatus.name())
                    .createdAt(java.time.Instant.now()).build());
            invoice.setStatus(status);
            logAfterCommit(id, type, previousStatus, status, status.name());
        } else {
            log.info("Invoice restriction is already applied: invoiceId={}, status={}", id, status);
        }
        return toResponse(invoice);
    }

    @Transactional
    public InvoiceResponse restore(
            String id,
            InvoiceType type,
            InvoiceStatus restrictedStatus,
            String actorId,
            boolean admin
    ) {
        String action = restrictedStatus == InvoiceStatus.BLOCKED ? "UNBLOCK" : "UNFREEZE";
        log.info("Invoice restoration requested: invoiceId={}, type={}, action={}, actorId={}, admin={}",
                id, type, action, actorId, admin);

        if (restrictedStatus != InvoiceStatus.BLOCKED && restrictedStatus != InvoiceStatus.FREEZE) {
            log.warn("Unsupported invoice restoration source status: invoiceId={}, sourceStatus={}",
                    id, restrictedStatus);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only BLOCKED and FREEZE can be restored");
        }

        BaseInvoiceEntity invoice = findAccessibleInvoice(id, type, actorId, admin);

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
        actionRepository.save(InvoiceAction.builder().invoiceId(id).userId(invoice.getUserId())
                .action(action).previousStatus(previousStatus.name())
                .createdAt(java.time.Instant.now()).build());
        invoice.setStatus(InvoiceStatus.ACTIVE);
        logAfterCommit(id, type, previousStatus, InvoiceStatus.ACTIVE, action);
        return toResponse(invoice);
    }

    private BaseInvoiceEntity findAccessibleInvoice(String id, InvoiceType type, String actorId, boolean admin) {
        BaseInvoiceEntity invoice = type == InvoiceType.CREDIT
                ? creditRepository.findByIdWithLock(id).orElseThrow(() -> notFound(id, type))
                : cardRepository.findByIdWithLock(id).orElseThrow(() -> notFound(id, type));

        if (!admin && !java.util.Objects.equals(invoice.getUserId(), actorId)) {
            log.warn("Invoice status access denied: invoiceId={}, type={}, actorId={}", id, type, actorId);
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        if (Boolean.TRUE.equals(invoice.getDeleted())) {
            log.warn("Invoice status change rejected for deleted invoice: invoiceId={}, type={}", id, type);
            throw new ResponseStatusException(HttpStatus.GONE, "Invoice is deleted");
        }
        if (invoice instanceof CardInvoice card && card.getInvoiceType() != type) throw notFound(id, type);
        return invoice;
    }

    private InvoiceResponse toResponse(BaseInvoiceEntity invoice) {
        return invoice instanceof CardInvoice card
                ? mapper.toInvoiceResponse(card) : mapper.toInvoiceResponse((CreditInvoice) invoice);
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
