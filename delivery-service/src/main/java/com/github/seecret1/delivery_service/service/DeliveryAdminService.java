package com.github.seecret1.delivery_service.service;

import com.github.seecret1.common.dto.PageResponse;
import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.model.DeliveryAdminFilter;

public interface DeliveryAdminService {

    PageResponse<DeliveryResponse> findAll(DeliveryAdminFilter filter);

    DeliveryResponse findById(String deliveryId);

    DeliveryResponse findByUserId(String userId);
}
