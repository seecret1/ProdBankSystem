package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.dto.recipient.PrimaryInvoiceResponse;

public interface RecipientInvoiceService {

    PrimaryInvoiceResponse setPrimary(String invoiceId);

}
