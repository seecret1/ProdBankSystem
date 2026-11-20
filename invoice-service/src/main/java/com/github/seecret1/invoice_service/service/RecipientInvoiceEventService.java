package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.entity.Invoice;

public interface RecipientInvoiceEventService {
    void enqueue(Invoice invoice, boolean active);
}
