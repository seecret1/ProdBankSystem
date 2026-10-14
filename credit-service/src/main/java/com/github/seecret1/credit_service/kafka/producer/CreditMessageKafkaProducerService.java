package com.github.seecret1.credit_service.kafka.producer;

import com.github.seecret1.credit_service.dto.order.OrderCreditDto;

public interface CreditMessageKafkaProducerService {

    void sendNoWait(OrderCreditDto message);

    void sendWithWait(OrderCreditDto message);
}
