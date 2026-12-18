package com.github.seecret1.userservice.kafka.producer;

import com.github.seecret1.userservice.dto.outbox.RecipientUserEvent;
import org.springframework.kafka.support.SendResult;

import java.util.concurrent.CompletableFuture;

public interface KafkaOutboxProducer {

    CompletableFuture<SendResult<String, RecipientUserEvent>> send(RecipientUserEvent event);
}
