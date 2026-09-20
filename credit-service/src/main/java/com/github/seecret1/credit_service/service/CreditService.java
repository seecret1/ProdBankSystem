package com.github.seecret1.credit_service.service;

import com.github.seecret1.credit_service.dto.request.CreditCreateRequest;
import com.github.seecret1.credit_service.dto.response.CreditResponse;

public interface CreditService {

    CreditResponse create(CreditCreateRequest request, String userId);
}
