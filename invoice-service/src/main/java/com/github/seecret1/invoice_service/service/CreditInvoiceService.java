package com.github.seecret1.invoice_service.service;

import com.github.seecret1.common.dto.PageResponse;
import com.github.seecret1.common.model.PageModel;
import com.github.seecret1.invoice_service.dto.request.CreditInvoiceCreateRequest;
import com.github.seecret1.invoice_service.dto.response.CreditInvoiceResponse;
import com.github.seecret1.invoice_service.dto.response.OperationResponse;

import java.util.List;

public interface CreditInvoiceService {

    CreditInvoiceResponse findById(String id);

    CreditInvoiceResponse findByCardId(String cardId);

    List<CreditInvoiceResponse> findByUserId(String userId);

    PageResponse<CreditInvoiceResponse> findAll(PageModel pageModel);

    PageResponse<OperationResponse> findInvoiceOperations(String id, PageModel pageModel);

    CreditInvoiceResponse create(CreditInvoiceCreateRequest request);

    void softDelete(String id, String deletedBy);

    void hardDelete(String id);
}
