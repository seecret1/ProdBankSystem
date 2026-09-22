package com.github.seecret1.credit_service.service;

import com.github.seecret1.credit_service.dto.request.CreditCreateRequest;
import com.github.seecret1.credit_service.dto.response.CreditResponse;
import com.github.seecret1.credit_service.entity.enums.CreditStatus;

public interface CreditService {

    CreditResponse create(CreditCreateRequest request, String userId);

    CreditResponse updateStatus(CreditStatus status, String creditId);
}
