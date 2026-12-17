package com.github.seecret1.cardservice.kafka.producer;

import com.github.seecret1.cardservice.dto.recipient.RecipientCardEvent;
import org.springframework.kafka.support.SendResult;

import java.util.concurrent.CompletableFuture;

public interface RecipientKafkaProducerService {

    CompletableFuture<SendResult<String, RecipientCardEvent>> send(String topic, String key, RecipientCardEvent event);
}
