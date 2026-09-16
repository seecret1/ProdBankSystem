package com.github.seecret1.invoice_service.service;

import com.github.seecret1.common.dto.PageResponse;
import com.github.seecret1.common.model.PageModel;
import com.github.seecret1.invoice_service.dto.request.CardCreditInvoiceCreateRequest;
import com.github.seecret1.invoice_service.dto.response.CardCreditInvoiceResponse;
import com.github.seecret1.invoice_service.dto.response.OperationResponse;

import java.util.List;

public interface CreditInvoiceService {

    CardCreditInvoiceResponse findById(String id);

    CardCreditInvoiceResponse findByCardId(String cardId);

    List<CardCreditInvoiceResponse> findByUserId(String userId);

    PageResponse<CardCreditInvoiceResponse> findAll(PageModel pageModel);

    PageResponse<OperationResponse> findInvoiceOperations(String id, PageModel pageModel);

    CardCreditInvoiceResponse create(CardCreditInvoiceCreateRequest request);

    void softDelete(String id, String deletedBy);

    void hardDelete(String id);
}
