package com.github.seecret1.invoice_service.service.impl;

import com.github.seecret1.common.dto.PageResponse;
import com.github.seecret1.common.model.PageModel;
import com.github.seecret1.invoice_service.dto.request.CardInvoiceCreateRequest;
import com.github.seecret1.invoice_service.dto.response.CardInvoiceResponse;
import com.github.seecret1.invoice_service.dto.response.OperationResponse;
import com.github.seecret1.invoice_service.entity.CardInvoice;
import com.github.seecret1.invoice_service.exception.non_retryable.InvoiceAlreadyExistsException;
import com.github.seecret1.invoice_service.exception.non_retryable.InvoiceNotFoundException;
import com.github.seecret1.invoice_service.mapper.CardInvoiceMapper;
import com.github.seecret1.invoice_service.mapper.OperationMapper;
import com.github.seecret1.invoice_service.repository.CardInvoiceRepository;
import com.github.seecret1.invoice_service.repository.InvoiceRepository;
import com.github.seecret1.invoice_service.service.CardInvoiceService;
import com.github.seecret1.invoice_service.service.InvoiceEntityService;
import com.github.seecret1.invoice_service.service.RecipientInvoiceEventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CardInvoiceServiceImpl implements CardInvoiceService {

    private final InvoiceEntityService invoiceEntityService;

    private final CardInvoiceRepository cardInvoiceRepository;

    private final InvoiceRepository invoiceRepository;

    private final CardInvoiceMapper cardInvoiceMapper;

    private final OperationMapper operationMapper;

    private final RecipientInvoiceEventService recipientInvoiceEventService;

    @Value("${user-service.client.api-key}")
    private String internalApiKey;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "cardInvoiceById", key = "#id")
    public CardInvoiceResponse findById(String id) {
        log.info("Get invoice by id: {}", id);
        CardInvoice invoice = findNotDeletedById(id);
        log.debug("Found invoice: {}", invoice.getId());
        return cardInvoiceMapper.toResponse(invoice);
    }

    @Override
    @Transactional(readOnly = true)
    public CardInvoiceResponse findByCardId(String cardId) {
        log.info("Get invoice by card ID: {}", cardId);
        CardInvoice invoice = cardInvoiceRepository.findByCardId(cardId)
                .orElseThrow(() -> new InvoiceNotFoundException(
                        "Invoice not found by card ID: " + cardId
                ));
        log.debug("Founded invoice: {} by card ID", invoice.getId());
        return cardInvoiceMapper.toResponse(invoice);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CardInvoiceResponse> findByUserId(String userId) {
        log.info("Find invoice by user ID: {}", userId);
        List<CardInvoice> invoice = cardInvoiceRepository.findByUserId(userId);
        log.debug("Founded invoices: {} by user ID", invoice.size());
        return cardInvoiceMapper.toResponseList(invoice);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "cardInvoiceAll", key = "#pageModel.toString()")
    public PageResponse<CardInvoiceResponse> findAll(PageModel pageModel) {
        log.info("Get all invoices page: {}, size: {}", pageModel.getNumber(), pageModel.getSize());
        Pageable pageable = pageModel.toPageRequest();
        var page = cardInvoiceRepository.findAllNotDeleted(pageable);
        log.debug("Found invoices totalElements: {}, totalPages: {}", page.getTotalElements(), page.getTotalPages());
        return new PageResponse<>(
                page.getTotalElements(),
                page.getTotalPages(),
                cardInvoiceMapper.toResponseList(page.getContent())
        );
    }

    @Override
    @Transactional(readOnly = true) //TODO: мб под снос
    public PageResponse<OperationResponse> findInvoiceOperations(String id, PageModel pageModel) {
        Pageable pageable = pageModel.toPageRequest();
        var page = cardInvoiceRepository.findAllOperationsInInvoice(id, pageable);
        log.debug("Found invoice operations: {}, size: {}", page, pageModel.getSize());
        return new PageResponse<>(
                page.getTotalElements(),
                page.getTotalPages(),
                operationMapper.toResponseList(page.getContent())
        );
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    @CacheEvict(value = {
            "invoiceView", "invoiceHistory", "cardInvoiceById", "cardInvoiceAll"
    }, allEntries = true)
    public CardInvoiceResponse create(CardInvoiceCreateRequest request) {
        log.info("Create invoice: cardId={}, invoiceNumber={}", request.cardId(), request.invoiceNumber());

        CardInvoice saved = generateCardInvoice(request);
        return cardInvoiceMapper.toResponse(saved);
    }

    @Override
    @Transactional
    @CacheEvict(value = {
            "invoiceView", "invoiceHistory", "cardInvoiceById", "cardInvoiceAll"
    }, allEntries = true)
    public void softDelete(String id, String deletedBy) {
        log.info("Soft delete invoice by id: {}", id);
        CardInvoice invoice = invoiceEntityService.findNotDeletedByIdForUpdate(id);
        String author = (deletedBy != null && !deletedBy.isBlank()) ? deletedBy : "system";
        invoice.softDelete(author);
        cardInvoiceRepository.save(invoice);
        if (invoice.isPrimaryAccount()) {
            recipientInvoiceEventService.enqueue(invoice, false);
        }
        log.info("Soft delete successful for id: {} by {}", id, author);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    @CacheEvict(value = {
            "invoiceView", "invoiceHistory", "cardInvoiceById", "cardInvoiceAll"
    }, allEntries = true)
    public CardInvoiceResponse createForOrder(CardInvoiceCreateRequest request) {
        var existing = cardInvoiceRepository.findByCardId(request.cardId());
        if (existing.isPresent()) {
            var invoice = existing.get();
            if (!java.util.Objects.equals(invoice.getUserId(), request.userId())
                    || invoice.getInvoiceType() != request.invoiceType()
                    || !java.util.Objects.equals(invoice.getCurrency(), request.currency())
                    || !Boolean.FALSE.equals(invoice.getDeleted())) {
                throw new InvoiceAlreadyExistsException("Existing invoice does not match card order: " + request.cardId());
            }
            log.debug("Reuse invoice for repeated card order: cardId={}, invoiceId={}",
                    request.cardId(), invoice.getId());
            return cardInvoiceMapper.toResponse(invoice);
        }
        return cardInvoiceMapper.toResponse(generateCardInvoice(request));
    }

    @Override
    @Transactional
    @CacheEvict(value = {
            "invoiceView", "invoiceHistory", "cardInvoiceById", "cardInvoiceAll"
    }, allEntries = true)
    public void hardDelete(String id) {
        log.info("Hard delete invoice by id: {}", id);
        CardInvoice invoice = cardInvoiceRepository.findByIdIncludingDeleted(id)
                .orElseThrow(() -> new InvoiceNotFoundException("Invoice not found by id: " + id));
        if (invoice.isPrimaryAccount()) {
            recipientInvoiceEventService.enqueue(invoice, false);
        }
        cardInvoiceRepository.delete(invoice);
        log.info("Hard delete successful for id: {}", id);
    }

    private CardInvoice findNotDeletedById(String id) {
        return cardInvoiceRepository.findByIdNotDeleted(id)
                .orElseThrow(() -> new InvoiceNotFoundException("Invoice not found by id: " + id));
    }

    private CardInvoice generateCardInvoice(CardInvoiceCreateRequest request) {
        if (invoiceRepository.existsByInvoiceNumber(request.invoiceNumber())) {
            throw new InvoiceAlreadyExistsException("Invoice already exists by invoiceNumber: " + request.invoiceNumber());
        }
        if (cardInvoiceRepository.existsByCardId(request.cardId())) {
            throw new InvoiceAlreadyExistsException("Invoice already exists by cardId: " + request.cardId());
        }

        CardInvoice entity = cardInvoiceMapper.toEntity(request);
        entity.setPrimaryAccount(!invoiceRepository.existsPrimaryCardInvoice(
                request.userId(), request.currency()));
        CardInvoice saved = cardInvoiceRepository.save(entity);
        if (saved.isPrimaryAccount()) {
            recipientInvoiceEventService.enqueue(saved, true);
        }
        log.info("Invoice created with id: {}", saved.getId());
        return saved;
    }
}
