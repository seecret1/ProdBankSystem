package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.dto.response.InvoiceResponse;
import com.github.seecret1.invoice_service.entity.enums.InvoiceStatus;
import com.github.seecret1.invoice_service.entity.enums.InvoiceType;

public interface InvoiceStatusService {

    InvoiceResponse restrict(String id, InvoiceType type, InvoiceStatus status);

    InvoiceResponse restore(String id, InvoiceType type, InvoiceStatus restrictedStatus);
}
