package com.github.seecret1.invoice_service.service.impl;

import com.github.seecret1.common.dto.PageResponse;
import com.github.seecret1.common.model.PageModel;
import com.github.seecret1.invoice_service.dto.request.CardCreditInvoiceCreateRequest;
import com.github.seecret1.invoice_service.dto.response.CardCreditInvoiceResponse;
import com.github.seecret1.invoice_service.dto.response.OperationResponse;
import com.github.seecret1.invoice_service.service.CreditInvoiceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor //TODO: написать логику
public class CreditInvoiceServiceImpl implements CreditInvoiceService {

    private final CreditInvoiceService creditInvoiceService;

    @Override
    public CardCreditInvoiceResponse findById(String id) {
        return null;
    }

    @Override
    public CardCreditInvoiceResponse findByCardId(String cardId) {
        return null;
    }

    @Override
    public List<CardCreditInvoiceResponse> findByUserId(String userId) {
        return List.of();
    }

    @Override
    public PageResponse<CardCreditInvoiceResponse> findAll(PageModel pageModel) {
        return null;
    }

    @Override
    public PageResponse<OperationResponse> findInvoiceOperations(String id, PageModel pageModel) {
        return null;
    }

    @Override
    public CardCreditInvoiceResponse create(CardCreditInvoiceCreateRequest request) {
        return null;
    }

    @Override
    public void softDelete(String id, String deletedBy) {

    }

    @Override
    public void hardDelete(String id) {

    }
}
