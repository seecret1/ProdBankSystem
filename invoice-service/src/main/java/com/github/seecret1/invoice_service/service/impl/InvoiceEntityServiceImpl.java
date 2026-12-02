package com.github.seecret1.invoice_service.service.impl;

import com.github.seecret1.invoice_service.config.CardLimitsConfig;
import com.github.seecret1.invoice_service.entity.CardInvoice;
import com.github.seecret1.invoice_service.exception.non_retryable.InvoiceAlreadyDeletedException;
import com.github.seecret1.invoice_service.exception.non_retryable.InvoiceNotFoundException;
import com.github.seecret1.invoice_service.repository.InvoiceRepository;
import com.github.seecret1.invoice_service.service.InvoiceEntityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceEntityServiceImpl implements InvoiceEntityService {

    private final InvoiceRepository invoiceRepository;

    private final CardLimitsConfig cardLimitsConfig;

    @Override
    @Transactional(readOnly = true)
    public Page<CardInvoice> findAllActive(Pageable pageable) {
        log.debug("Find all active use pageable: {}", pageable);
        var invoices = invoiceRepository.findAllActiveCards(pageable);
        log.debug("Founded page active invoices: {}", invoices);
        return invoices;
    }

    @Override
    @Transactional
    public CardInvoice findNotDeletedByIdForUpdate(String id) {
        var invoice = invoiceRepository.findByIdForUpdate(id).orElseThrow(() -> {
            var deletedOpt = invoiceRepository.findById(id);
            if (deletedOpt.isPresent() && Boolean.TRUE.equals(deletedOpt.get().getDeleted())) {
                return new InvoiceAlreadyDeletedException(
                        "Invoice already soft-deleted by id: " + id + " by " + deletedOpt.get().getDeletedBy()
                );
            }
            return new InvoiceNotFoundException("Invoice not found by id: " + id);
        });

        if (invoice instanceof CardInvoice cardInvoice) {
            return cardInvoice;
        }
        throw new InvoiceNotFoundException("Card invoice not found by id: " + id);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CardInvoice updateSpendingAndFreeLimits(CardInvoice invoice) {
        invoice.setSpendingLimit(cardLimitsConfig.getMaxLimitForType(invoice.getInvoiceType()));
        invoice.setFreeLimit(cardLimitsConfig.getCommissionLimitForType(invoice.getInvoiceType()));
        return invoice;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    @CacheEvict(value = {
            "invoiceView", "invoiceHistory", "cardInvoiceById", "cardInvoiceAll"
    }, allEntries = true)
    public void saveAll(List<CardInvoice> invoiceList) {
        log.info("Save all invoices, size: {}", invoiceList.size());
        invoiceRepository.saveAll(invoiceList);
        log.debug("Invoice list successfully save");
    }
}
