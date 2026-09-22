package com.github.seecret1.order_service.kafka.producer;

import com.github.seecret1.order_service.dto.OrderDto;

public interface OrderInnerRequestKafkaProducerService<T extends OrderDto> {

    void sendNoWait(T order);

    void sendWithWait(T order);
}
