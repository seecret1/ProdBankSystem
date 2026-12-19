package com.github.seecret1.cardservice.service.processing;

import com.github.seecret1.cardservice.config.kafka.properties.KafkaProperties;
import com.github.seecret1.cardservice.dto.order.message.OrderUpdateCardDto;
import com.github.seecret1.cardservice.entity.enums.CardAction;
import com.github.seecret1.cardservice.entity.enums.CardActionStatus;
import com.github.seecret1.cardservice.kafka.producer.CardUpdateKafkaProducerService;
import com.github.seecret1.cardservice.service.impl.CardActionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CardActionProcessing {

    private final KafkaProperties kafkaProperties;

    private final CardActionService cardActionService;

    private final CardUpdateKafkaProducerService cardUpdateKafkaProducerService;

    public OrderUpdateCardDto request(String cardId, CardAction action, String requestId) {
        var request = cardActionService.request(cardId, action, requestId);

        if (request.getStatus() == CardActionStatus.PENDING) {
            send(kafkaProperties.getOrdersUpdateCard(), request);
        }
        return request;
    }

    public void complete(OrderUpdateCardDto result) {
        var completed = cardActionService.complete(result);
        send(kafkaProperties.getCardActionCompleted(), completed);
    }

    private void send(String topic, OrderUpdateCardDto dto) {
        try {
            cardUpdateKafkaProducerService
                    .sendWithWait(topic, dto);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
