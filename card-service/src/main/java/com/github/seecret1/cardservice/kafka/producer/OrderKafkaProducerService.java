package com.github.seecret1.cardservice.kafka.producer;

import com.github.seecret1.cardservice.dto.order.message.OrderCardDto;
import org.springframework.kafka.support.SendResult;

import java.util.concurrent.CompletableFuture;

public interface OrderKafkaProducerService {

    void sendNoWait(OrderCardDto dto);

    void sendWithWait(OrderCardDto dto);
}
