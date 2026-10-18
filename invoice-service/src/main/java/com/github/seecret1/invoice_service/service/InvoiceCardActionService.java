package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.dto.order.OrderInvoiceDto;
import com.github.seecret1.invoice_service.dto.message.BaseMessage;
import com.github.seecret1.invoice_service.dto.response.InvoiceResponse;
import com.github.seecret1.invoice_service.mapper.InvoiceMapper;
import com.github.seecret1.invoice_service.entity.*;
import com.github.seecret1.invoice_service.entity.enums.*;
import com.github.seecret1.invoice_service.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceCardActionService {

    private final InvoiceRepository invoiceRepository;

    private final InvoiceCardActionRepository invoiceCardActionRepository;

    private final InvoiceMapper invoiceMapper;

    @Transactional(readOnly = true)
    public BaseMessage check(OrderInvoiceDto request) {
        request.validateAction();
        if (request.getAction() != CardAction.EXTENDING) {
            throw new IllegalArgumentException("Only extension checks all accounts");
        }
        var invoices = new ArrayList<InvoiceResponse>();

        invoiceRepository.findByUserIdAndDeletedFalse(request.getUserId())
                .forEach(i -> invoices.add(toResponse(i)));

        return invoiceMapper.toResponse(request, OrderStatus.SUCCESS, "User invoices checked", invoices);
    }

    @Transactional
    public BaseMessage apply(OrderInvoiceDto request) {
        request.validateAction();
        Invoice invoice = invoiceRepository.findByIdForUpdate(request.getInvoiceId()).orElse(null);

        var previous = invoiceCardActionRepository.findById(request.getOrderId());

        if (previous.isPresent()) {
            var done = previous.get();
            if (!done.getInvoiceId().equals(request.getInvoiceId()) || !done.getCardId().equals(request.getProductId())
                    || !done.getUserId().equals(request.getUserId()) || done.getAction() != request.getAction()
                    || !Objects.equals(done.getDateExpiry(), request.getDateExpiry())) {
                throw new IllegalArgumentException("Action ID already used");
            }
            return invoiceMapper.toResponse(request, OrderStatus.valueOf(done.getStatus().name()), done.getMessage(), null);
        }
        OrderStatus status = OrderStatus.SUCCESS;
        String message = "Invoice action completed";
        try {
            validateTarget(invoice, request);
            if (invoice.getStatus() != InvoiceStatus.ACTIVE || invoice.getBalance().signum() < 0) {
                throw new IllegalArgumentException("Invoice does not allow extension");
            }
        } catch (IllegalArgumentException ex) {
            status = OrderStatus.REJECTED;
            message = ex.getMessage();
        }
        invoiceCardActionRepository.save(InvoiceCardAction.builder().id(request.getOrderId()).invoiceId(request.getInvoiceId())
                .cardId(request.getProductId()).userId(request.getUserId()).action(request.getAction())
                .dateExpiry(request.getDateExpiry()).status(CardActionStatus.valueOf(status.name())).message(message).build());
        return invoiceMapper.toResponse(request, status, message, null);
    }

    private void validateTarget(Invoice invoice, OrderInvoiceDto request) {
        if (invoice == null || Boolean.TRUE.equals(invoice.getDeleted())
                || !invoice.getUserId().equals(request.getUserId())) {
            throw new IllegalArgumentException("Invoice not found or unavailable");
        }
        if (invoice.getInvoiceType() != request.getInvoiceType()) {
            throw new IllegalArgumentException("Invoice type does not match the request");
        }
        if (invoice instanceof CardInvoice card && (!card.getCardId().equals(request.getProductId())
                || card.getInvoiceType() == InvoiceType.CREDIT)) {
            throw new IllegalArgumentException("Invoice does not belong to this card");
        }
        if (invoice instanceof CreditInvoice credit && (!credit.getCreditId().equals(request.getProductId())
                || credit.getCreditType() != CreditType.CARD)) {
            throw new IllegalArgumentException("Loan invoice cannot be changed by a card action");
        }
    }

    private InvoiceResponse toResponse(Invoice invoice) {
        if (invoice instanceof CardInvoice card) {
            return invoiceMapper.toInvoiceResponse(card);
        }
        if (invoice instanceof CreditInvoice credit) {
            return invoiceMapper.toInvoiceResponse(credit);
        }
        throw new IllegalArgumentException("Unsupported invoice type: " + invoice.getClass().getName());
    }
}
