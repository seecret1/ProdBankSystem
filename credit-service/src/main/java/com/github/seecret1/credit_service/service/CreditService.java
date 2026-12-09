package com.github.seecret1.credit_service.service;

import com.github.seecret1.credit_service.dto.request.CreditCreateRequest;
import com.github.seecret1.credit_service.dto.response.CreditResponse;
import com.github.seecret1.credit_service.entity.enums.CreditStatus;

import java.util.List;

public interface CreditService {

    CreditResponse create(CreditCreateRequest request, String userId);

    List<CreditResponse> findAllByUserId(String userId);

    CreditResponse findById(String creditId, String userId);

    CreditResponse processOrderResponse(CreditStatus status, String creditId, String userId, String invoiceId);
}
