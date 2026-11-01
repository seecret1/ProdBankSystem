package com.github.seecret1.delivery_service.service;

import com.github.seecret1.delivery_service.dto.BaseMessage;
import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.dto.order.OrderCardDeliveryDto;

public interface DeliveryService {

    DeliveryResponse create(OrderCardDeliveryDto event);

    DeliveryResponse track(String orderId);

}
