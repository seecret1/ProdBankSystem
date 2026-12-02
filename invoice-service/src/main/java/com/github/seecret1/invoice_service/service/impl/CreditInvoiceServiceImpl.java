package com.github.seecret1.invoice_service.service.impl;

import com.github.seecret1.common.dto.PageResponse;
import com.github.seecret1.common.model.PageModel;
import com.github.seecret1.invoice_service.dto.request.CreditInvoiceCreateRequest;
import com.github.seecret1.invoice_service.dto.response.CreditInvoiceResponse;
import com.github.seecret1.invoice_service.dto.response.OperationResponse;
import com.github.seecret1.invoice_service.entity.CreditInvoice;
import com.github.seecret1.invoice_service.exception.non_retryable.InvoiceAlreadyDeletedException;
import com.github.seecret1.invoice_service.exception.non_retryable.InvoiceAlreadyExistsException;
import com.github.seecret1.invoice_service.exception.non_retryable.InvoiceNotFoundException;
import com.github.seecret1.invoice_service.mapper.CreditInvoiceMapper;
import com.github.seecret1.invoice_service.mapper.OperationMapper;
import com.github.seecret1.invoice_service.repository.CreditInvoiceRepository;
import com.github.seecret1.invoice_service.repository.InvoiceRepository;
import com.github.seecret1.invoice_service.service.CreditInvoiceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CreditInvoiceServiceImpl implements CreditInvoiceService {

    private final CreditInvoiceRepository creditRepository;

    private final InvoiceRepository invoiceRepository;

    private final CreditInvoiceMapper mapper;

    private final OperationMapper operationMapper;

    @Override
    @Transactional(readOnly = true)
    public CreditInvoiceResponse findById(String id) {
        return mapper.toResponse(findNotDeletedById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public CreditInvoiceResponse findByCardId(String cardId) {
        CreditInvoice invoice = creditRepository.findByCreditIdNotDeleted(cardId)
                .orElseThrow(() -> new InvoiceNotFoundException("Credit invoice not found by card ID: " + cardId));
        return mapper.toResponse(invoice);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CreditInvoiceResponse> findByUserId(String userId) {
        return mapper.toResponseList(creditRepository.findByUserIdNotDeleted(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CreditInvoiceResponse> findAll(PageModel pageModel) {
        var page = creditRepository.findAllNotDeleted(pageModel.toPageRequest());
        return new PageResponse<>(page.getTotalElements(), page.getTotalPages(),
                mapper.toResponseList(page.getContent()));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OperationResponse> findInvoiceOperations(String id, PageModel pageModel) {
        findNotDeletedById(id);
        Pageable pageable = pageModel.toPageRequest();
        var page = creditRepository.findAllOperationsInInvoice(id, pageable);
        return new PageResponse<>(page.getTotalElements(), page.getTotalPages(),
                operationMapper.toResponseList(page.getContent()));
    }

    @Override
    @Transactional
    @CacheEvict(value = {"invoiceView", "invoiceHistory"}, allEntries = true)
    public CreditInvoiceResponse create(CreditInvoiceCreateRequest request) {
        if (invoiceRepository.existsByInvoiceNumber(request.invoiceNumber())) {
            throw new InvoiceAlreadyExistsException("Invoice already exists by invoiceNumber: " + request.invoiceNumber());
        }
        if (creditRepository.existsByCreditId(request.creditId())) {
            throw new InvoiceAlreadyExistsException("Credit invoice already exists by creditId: " + request.creditId());
        }
        CreditInvoice saved = creditRepository.save(mapper.toEntity(request));
        log.info("Credit invoice created: {}", saved.getId());
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"invoiceView", "invoiceHistory"}, allEntries = true)
    public void softDelete(String id, String deletedBy) {
        CreditInvoice invoice = creditRepository.findById(id)
                .orElseThrow(() -> new InvoiceNotFoundException("Credit invoice not found by id: " + id));
        if (Boolean.TRUE.equals(invoice.getDeleted())) {
            throw new InvoiceAlreadyDeletedException("Credit invoice already soft-deleted by id: " + id);
        }
        invoice.softDelete(deletedBy != null && !deletedBy.isBlank() ? deletedBy : "system");
        creditRepository.save(invoice);
    }

    @Override
    @Transactional
    @CacheEvict(value = {"invoiceView", "invoiceHistory"}, allEntries = true)
    public void hardDelete(String id) {
        CreditInvoice invoice = creditRepository.findById(id)
                .orElseThrow(() -> new InvoiceNotFoundException("Credit invoice not found by id: " + id));
        creditRepository.delete(invoice);
    }

    private CreditInvoice findNotDeletedById(String id) {
        return creditRepository.findByIdNotDeleted(id)
                .orElseThrow(() -> new InvoiceNotFoundException("Credit invoice not found by id: " + id));
    }
}
