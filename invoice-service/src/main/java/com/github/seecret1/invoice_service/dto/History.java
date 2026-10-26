package com.github.seecret1.invoice_service.dto;

import com.github.seecret1.invoice_service.dto.response.OperationResponse;
import com.github.seecret1.invoice_service.entity.InvoiceAction;
import com.github.seecret1.invoice_service.entity.InvoiceCardAction;

import java.util.List;

public record History(

        List<OperationResponse> operations,

        List<InvoiceAction> invoiceActions,

        List<InvoiceCardAction> cardActions,

        boolean hasNext
) {}
