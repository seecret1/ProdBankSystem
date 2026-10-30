package com.github.seecret1.delivery_service.service;

import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;

public interface DeliveryOrderWorkflowService {

    DeliveryResponse updateStatusOrders(String orderDeliveryId, DeliveryStatus status);
}
