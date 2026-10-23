package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.dto.History;
import com.github.seecret1.invoice_service.dto.response.*;
import com.github.seecret1.invoice_service.entity.*;
import com.github.seecret1.invoice_service.entity.enums.InvoiceType;
import com.github.seecret1.invoice_service.mapper.*;
import com.github.seecret1.invoice_service.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InvoiceViewService {

    @Value("${app.invoices.view.page-size}")
    private int pageSize;

    private final InvoiceRepository invoiceRepository;

    private final InvoiceMapper mapper;

    private final OperationMapper operations;

    private final InvoiceActionRepository actionRepository;

    private final InvoiceCardActionRepository cardActionRepository;

    private final OperationRepository operationRepository;

    private Invoice owned(String id, InvoiceType type, String userId) {
        Invoice invoice = invoiceRepository.findByIdNotDeleted(id).orElseThrow(this::missing);
        if (!Objects.equals(invoice.getUserId(), userId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        if (invoice.getInvoiceType() != type) throw missing();
        return invoice;
    }
    private ResponseStatusException missing() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found"); }

    public InvoiceResponse get(String id, InvoiceType type, String userId) {
        var invoice = owned(id, type, userId);
        return invoice instanceof CardInvoice c
                ? mapper.toInvoiceResponse(c)
                : mapper.toInvoiceResponse((CreditInvoice) invoice);
    }

    public History history(String id, InvoiceType type, String userId, int page) {
        owned(id, type, userId);
        var operationPage = operationRepository
                .findInvoiceHistory(id, PageRequest.of(page, pageSize));
        var events = actionRepository
                .findByInvoiceIdAndUserId(id, userId, PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        var requests = cardActionRepository
                .findByInvoiceIdAndUserId(id, userId, PageRequest.of(page, pageSize, Sort.by("id")));

        return new History(
                operationPage.getContent().stream()
                        .map(operations::toResponse)
                        .toList(),
                events.getContent(),
                requests.getContent(),
                operationPage.hasNext() || events.hasNext() || requests.hasNext()
        );
    }
}
