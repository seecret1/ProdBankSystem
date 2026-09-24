package com.github.seecret1.credit_service.service;

import com.github.seecret1.credit_service.dto.request.CreditCreateRequest;
import com.github.seecret1.credit_service.dto.response.CreditResponse;
import com.github.seecret1.credit_service.entity.enums.CreditStatus;

public interface CreditService {

    CreditResponse create(CreditCreateRequest request, String userId);

    CreditResponse processOrderResponse(CreditStatus status, String creditId, String userId, String invoiceId);
}
