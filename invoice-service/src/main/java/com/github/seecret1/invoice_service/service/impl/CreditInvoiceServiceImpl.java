package com.github.seecret1.invoice_service.service.impl;

import com.github.seecret1.common.dto.PageResponse;
import com.github.seecret1.common.model.PageModel;
import com.github.seecret1.invoice_service.dto.request.CardCreditInvoiceCreateRequest;
import com.github.seecret1.invoice_service.dto.response.CardCreditInvoiceResponse;
import com.github.seecret1.invoice_service.dto.response.InvoiceResponse;
import com.github.seecret1.invoice_service.dto.response.OperationResponse;
import com.github.seecret1.invoice_service.entity.CreditInvoice;
import com.github.seecret1.invoice_service.exception.InvoiceAlreadyDeletedException;
import com.github.seecret1.invoice_service.exception.InvoiceAlreadyExistsException;
import com.github.seecret1.invoice_service.exception.InvoiceNotFoundException;
import com.github.seecret1.invoice_service.mapper.CreditInvoiceMapper;
import com.github.seecret1.invoice_service.mapper.OperationMapper;
import com.github.seecret1.invoice_service.repository.CreditInvoiceRepository;
import com.github.seecret1.invoice_service.service.CreditInvoiceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CreditInvoiceServiceImpl implements CreditInvoiceService {

    private final CreditInvoiceRepository repository;

    private final CreditInvoiceMapper mapper;

    private final OperationMapper operationMapper;

    @Override
    @Transactional(readOnly = true)
    public CardCreditInvoiceResponse findById(String id) {
        return mapper.toResponse(findNotDeletedById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public CardCreditInvoiceResponse findByCardId(String cardId) {
        CreditInvoice invoice = repository.findByCardIdNotDeleted(cardId)
                .orElseThrow(() -> new InvoiceNotFoundException("Credit invoice not found by card ID: " + cardId));
        return mapper.toResponse(invoice);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CardCreditInvoiceResponse> findByUserId(String userId) {
        return mapper.toResponseList(repository.findByUserIdNotDeleted(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CardCreditInvoiceResponse> findAll(PageModel pageModel) {
        var page = repository.findAllNotDeleted(pageModel.toPageRequest());
        return new PageResponse<>(page.getTotalElements(), page.getTotalPages(),
                mapper.toResponseList(page.getContent()));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OperationResponse> findInvoiceOperations(String id, PageModel pageModel) {
        findNotDeletedById(id);
        Pageable pageable = pageModel.toPageRequest();
        var page = repository.findAllOperationsInInvoice(id, pageable);
        return new PageResponse<>(page.getTotalElements(), page.getTotalPages(),
                operationMapper.toResponseList(page.getContent()));
    }

    @Override
    @Transactional
    public CardCreditInvoiceResponse create(CardCreditInvoiceCreateRequest request) {
        if (repository.existsByInvoiceNumber(request.invoiceNumber())) {
            throw new InvoiceAlreadyExistsException("Invoice already exists by invoiceNumber: " + request.invoiceNumber());
        }
        if (repository.existsByCardId(request.cardId())) {
            throw new InvoiceAlreadyExistsException("Credit invoice already exists by cardId: " + request.cardId());
        }
        if (repository.existsByCreditId(request.creditId())) {
            throw new InvoiceAlreadyExistsException("Credit invoice already exists by creditId: " + request.creditId());
        }
        CreditInvoice saved = repository.save(mapper.toEntity(request));
        log.info("Credit invoice created: {}", saved.getId());
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void softDelete(String id, String deletedBy) {
        CreditInvoice invoice = repository.findById(id)
                .orElseThrow(() -> new InvoiceNotFoundException("Credit invoice not found by id: " + id));
        if (Boolean.TRUE.equals(invoice.getDeleted())) {
            throw new InvoiceAlreadyDeletedException("Credit invoice already soft-deleted by id: " + id);
        }
        invoice.softDelete(deletedBy != null && !deletedBy.isBlank() ? deletedBy : "system");
        repository.save(invoice);
    }

    @Override
    @Transactional
    public void hardDelete(String id) {
        CreditInvoice invoice = repository.findById(id)
                .orElseThrow(() -> new InvoiceNotFoundException("Credit invoice not found by id: " + id));
        repository.delete(invoice);
    }

    private CreditInvoice findNotDeletedById(String id) {
        return repository.findByIdNotDeleted(id)
                .orElseThrow(() -> new InvoiceNotFoundException("Credit invoice not found by id: " + id));
    }
}
