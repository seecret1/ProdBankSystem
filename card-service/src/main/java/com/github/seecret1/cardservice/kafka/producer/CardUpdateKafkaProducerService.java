package com.github.seecret1.cardservice.kafka.producer;

import com.github.seecret1.cardservice.dto.order.message.OrderUpdateCardDto;

public interface CardUpdateKafkaProducerService {

    void sendNoWait(String topic, OrderUpdateCardDto dto);

    void sendWithWait(String topic, OrderUpdateCardDto dto);
}
