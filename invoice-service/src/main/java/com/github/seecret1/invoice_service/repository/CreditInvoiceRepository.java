package com.github.seecret1.invoice_service.repository;

import com.github.seecret1.invoice_service.entity.CreditInvoice;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CreditInvoiceRepository extends JpaRepository<CreditInvoice, String> {
}
