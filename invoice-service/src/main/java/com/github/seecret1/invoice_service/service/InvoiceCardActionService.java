package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.dto.message.BaseMessage;
import com.github.seecret1.invoice_service.dto.order.OrderInvoiceDto;

public interface InvoiceCardActionService {

    BaseMessage check(OrderInvoiceDto request);

    BaseMessage apply(OrderInvoiceDto request);
}
