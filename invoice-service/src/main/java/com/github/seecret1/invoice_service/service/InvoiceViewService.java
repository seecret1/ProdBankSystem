package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.dto.History;
import com.github.seecret1.invoice_service.dto.response.InvoiceResponse;
import com.github.seecret1.invoice_service.entity.enums.InvoiceType;

public interface InvoiceViewService {

    InvoiceResponse get(String id, InvoiceType type);

    History history(String id, InvoiceType type, int page);
}
