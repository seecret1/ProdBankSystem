package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.dto.response.InvoiceResponse;
import com.github.seecret1.invoice_service.entity.*;
import com.github.seecret1.invoice_service.entity.enums.*;
import com.github.seecret1.invoice_service.mapper.InvoiceMapper;
import com.github.seecret1.invoice_service.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class InvoiceStatusService {
    private final CardInvoiceRepository cards;
    private final CreditInvoiceRepository credits;
    private final InvoiceMapper mapper;

    @Transactional
    public InvoiceResponse restrict(String id, InvoiceType type, InvoiceStatus status, String actorId, boolean admin) {
        if (status != InvoiceStatus.BLOCKED && status != InvoiceStatus.FREEZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only BLOCKED and FREEZE are supported");
        }
        BaseInvoiceEntity invoice = type == InvoiceType.CREDIT
                ? credits.findByIdWithLock(id).orElseThrow(() -> notFound())
                : cards.findByIdWithLock(id).orElseThrow(() -> notFound());
        if (!admin && !java.util.Objects.equals(invoice.getUserId(), actorId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        if (Boolean.TRUE.equals(invoice.getDeleted())) {
            throw new ResponseStatusException(HttpStatus.GONE, "Invoice is deleted");
        }
        if (invoice instanceof CardInvoice card && card.getInvoiceType() != type) throw notFound();
        if (invoice.getStatus() == InvoiceStatus.BLOCKED && status == InvoiceStatus.FREEZE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Blocked invoice cannot be frozen");
        }
        invoice.setStatus(status);
        return invoice instanceof CardInvoice card
                ? mapper.toInvoiceResponse(card) : mapper.toInvoiceResponse((CreditInvoice) invoice);
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found");
    }
}
