package com.github.seecret1.invoice_service.repository;

import com.github.seecret1.invoice_service.entity.InvoiceCardAction;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceCardActionRepository extends JpaRepository<InvoiceCardAction, String> {
    org.springframework.data.domain.Page<InvoiceCardAction> findByInvoiceIdAndUserId(
            String invoiceId, String userId, org.springframework.data.domain.Pageable pageable);
}
