package com.github.seecret1.order_service.service.processed;

import com.github.seecret1.order_service.dto.OrderDto;

public interface OrderProcessing<T extends OrderDto> {

    void processOrder(T event);

}
