package com.github.seecret1.order_service.service;

import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.dto.invoice.InvoiceResponse;

import java.util.List;

public interface OrderBaseMessageService {

    void processingInvoice(BaseMessage message, List<InvoiceResponse> invoiceResponses);

    void processingResponseInService(BaseMessage message);
}
