package com.github.seecret1.invoice_service.repository;
import com.github.seecret1.invoice_service.entity.InvoiceAction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
public interface InvoiceActionRepository extends JpaRepository<InvoiceAction, String> {
    Page<InvoiceAction> findByInvoiceIdAndUserId(String invoiceId, String userId, Pageable pageable);
}
