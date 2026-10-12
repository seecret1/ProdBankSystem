package com.github.seecret1.cardservice.kafka;

import com.github.seecret1.cardservice.dto.order.message.OrderUpdateCardDto;
import com.github.seecret1.cardservice.entity.enums.CardAction;
import com.github.seecret1.cardservice.entity.enums.CardActionStatus;
import com.github.seecret1.cardservice.service.CardActionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class CardActionMessaging {

    @Value("${app.kafka.orders-update-card:orders-update-card}")
    private String requestsTopic;

    @Value("${app.kafka.card-action-completed:card-action-completed}")
    private String completedTopic;

    private final CardActionService service;

    private final KafkaTemplate<String, OrderUpdateCardDto> cardActionKafkaTemplate;

    public OrderUpdateCardDto request(String cardId, CardAction action, String actorId, boolean admin, String requestId) {
        var request = service.request(cardId, action, actorId, admin, requestId);
        // The request transaction has committed before publication. HTTP retries reuse the same key.
        if (request.getStatus() == CardActionStatus.PENDING) send(requestsTopic, request);
        return request;
    }

    @KafkaListener(
            topics = "${app.kafka.card-action-results:card-action-results}",
            containerFactory = "cardActionKafkaListenerContainerFactory"
    )
    public void complete(OrderUpdateCardDto result) {
        var completed = service.complete(result); // DB commits before acknowledgement is sent.
        send(completedTopic, completed);
    }

    private void send(String topic, OrderUpdateCardDto dto) {
        try { cardActionKafkaTemplate.send(topic, dto.getCardId(), dto).get(10, TimeUnit.SECONDS); }
        catch (InterruptedException ex) { Thread.currentThread().interrupt(); throw new IllegalStateException(ex); }
        catch (Exception ex) { throw new IllegalStateException(ex); }
    }
}
