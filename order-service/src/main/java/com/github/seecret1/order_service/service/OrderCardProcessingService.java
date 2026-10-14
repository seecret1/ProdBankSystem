package com.github.seecret1.order_service.service;

import com.github.seecret1.order_service.dto.OrderDto;

public interface OrderCardProcessingService<T extends OrderDto> {

    void createOrder(T event);
}
