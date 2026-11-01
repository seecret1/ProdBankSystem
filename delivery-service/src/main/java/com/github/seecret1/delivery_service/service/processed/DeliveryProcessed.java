package com.github.seecret1.delivery_service.service.processed;

import com.github.seecret1.delivery_service.dto.BaseMessage;
import com.github.seecret1.delivery_service.dto.order.OrderCardDeliveryDto;

public interface DeliveryProcessed {

    BaseMessage process(OrderCardDeliveryDto event);
}
