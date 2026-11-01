package com.github.seecret1.delivery_service.service.processed;

import com.github.seecret1.delivery_service.dto.order.OrderCardDeliveryDto;
import com.github.seecret1.delivery_service.entity.Recipient;

public interface RecipientProcessed {

    Recipient processDelivery(OrderCardDeliveryDto dto);
}
