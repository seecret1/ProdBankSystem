package com.github.seecret1.order_service.service.processed;

import com.github.seecret1.order_service.dto.BaseMessage;

public interface DeliveryResultProcessed {

    void processDelivery(BaseMessage message);
}
