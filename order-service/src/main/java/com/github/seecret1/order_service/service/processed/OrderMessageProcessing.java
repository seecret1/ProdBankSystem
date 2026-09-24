package com.github.seecret1.order_service.service.processed;

import com.github.seecret1.order_service.dto.BaseMessage;

public interface OrderMessageProcessing {

    void processMessage(BaseMessage message);

    void processMessageOnInvoiceService(BaseMessage message);
}
