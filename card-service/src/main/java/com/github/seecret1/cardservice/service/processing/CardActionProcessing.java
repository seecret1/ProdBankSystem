package com.github.seecret1.cardservice.service.processing;

import com.github.seecret1.cardservice.dto.order.message.OrderUpdateCardDto;
import com.github.seecret1.cardservice.entity.enums.CardAction;
import com.github.seecret1.cardservice.entity.enums.CardActionStatus;
import com.github.seecret1.cardservice.service.impl.CardActionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class CardActionProcessing {

    @Value("${app.kafka.orders-update-card:orders-update-card}")
    private String requestsTopic;

    @Value("${app.kafka.card-action-completed:card-action-completed}")
    private String completedTopic;

    private final CardActionService cardActionService;

    private final KafkaTemplate<String, OrderUpdateCardDto> cardActionKafkaTemplate;

    public OrderUpdateCardDto request(String cardId, CardAction action, String requestId) {
        var request = cardActionService.request(cardId, action, requestId);

        if (request.getStatus() == CardActionStatus.PENDING) {
            send(requestsTopic, request);
        }
        return request;
    }

    public void complete(OrderUpdateCardDto result) {
        var completed = cardActionService.complete(result);
        send(completedTopic, completed);
    }

    private void send(String topic, OrderUpdateCardDto dto) {
        try {
            cardActionKafkaTemplate
                    .send(topic, dto.getCardId(), dto)
                    .get(10, TimeUnit.SECONDS);
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
        catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
