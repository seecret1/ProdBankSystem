package com.github.seecret1.invoice_service.service.impl;

import com.github.seecret1.invoice_service.dto.History;
import com.github.seecret1.invoice_service.dto.response.InvoiceResponse;
import com.github.seecret1.invoice_service.entity.CardInvoice;
import com.github.seecret1.invoice_service.entity.CreditInvoice;
import com.github.seecret1.invoice_service.entity.Invoice;
import com.github.seecret1.invoice_service.entity.enums.InvoiceType;
import com.github.seecret1.invoice_service.mapper.InvoiceMapper;
import com.github.seecret1.invoice_service.mapper.OperationMapper;
import com.github.seecret1.invoice_service.repository.InvoiceActionRepository;
import com.github.seecret1.invoice_service.repository.InvoiceCardActionRepository;
import com.github.seecret1.invoice_service.repository.InvoiceRepository;
import com.github.seecret1.invoice_service.repository.OperationRepository;
import com.github.seecret1.invoice_service.service.InvoiceViewService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InvoiceViewServiceImpl implements InvoiceViewService {

    @Value("${app.invoices.view.page-size}")
    private int pageSize;

    private final InvoiceRepository invoiceRepository;
    private final InvoiceMapper mapper;
    private final OperationMapper operations;
    private final InvoiceActionRepository actionRepository;
    private final InvoiceCardActionRepository cardActionRepository;
    private final OperationRepository operationRepository;

    @Override
    @Cacheable(value = "invoiceView", key = "{#id, #type}")
    public InvoiceResponse get(String id, InvoiceType type) {
        var invoice = findInvoice(id, type);
        return invoice instanceof CardInvoice card
                ? mapper.toInvoiceResponse(card)
                : mapper.toInvoiceResponse((CreditInvoice) invoice);
    }

    @Override
    @Cacheable(value = "invoiceHistory", key = "{#id, #type, #page}")
    public History history(String id, InvoiceType type, int page) {
        var invoice = findInvoice(id, type);
        String ownerId = invoice.getUserId();
        var operationPage = operationRepository
                .findInvoiceHistory(id, PageRequest.of(page, pageSize));
        var events = actionRepository.findByInvoiceIdAndUserId(
                id,
                ownerId,
                PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt", "id"))
        );
        var requests = cardActionRepository.findByInvoiceIdAndUserId(
                id,
                ownerId,
                PageRequest.of(page, pageSize, Sort.by("id"))
        );

        return new History(
                operationPage.getContent().stream()
                        .map(operations::toResponse)
                        .toList(),
                events.getContent(),
                requests.getContent(),
                operationPage.hasNext() || events.hasNext() || requests.hasNext()
        );
    }

    private Invoice findInvoice(String id, InvoiceType type) {
        Invoice invoice = invoiceRepository.findByIdNotDeleted(id).orElseThrow(this::missing);
        if (invoice.getInvoiceType() != type) {
            throw missing();
        }
        return invoice;
    }

    private ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found");
    }
}
