package com.github.seecret1.credit_service.service.processing;

import com.github.seecret1.credit_service.dto.order.BaseMessage;

public interface CreditProcessingService {

    void processOrderResponse(BaseMessage message);
}
