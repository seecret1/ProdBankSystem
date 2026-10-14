package com.github.seecret1.order_service.kafka;

import com.github.seecret1.order_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.dto.card.OrderUpdateCardDto;
import com.github.seecret1.order_service.dto.invoice.OrderInvoiceDto;
import com.github.seecret1.order_service.mapper.OrderCardActionManualMapper;
import com.github.seecret1.order_service.service.impl.OrderUpdateCardServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class CardActionMessaging {

    @Value("${app.kafka.request-invoice-topic}")
    private String checkTopic;

    @Value("${app.kafka.invoice-actions-topic:invoice-actions}")
    private String invoiceTopic;

    @Value("${app.kafka.card-action-results:card-action-results}")
    private String cardTopic;

    private final KafkaProperties kafkaProperties; //TODO: вынести все топики сюда

    private final OrderCardActionManualMapper mapper;

    private final OrderUpdateCardServiceImpl service;

    private final KafkaTemplate<String, OrderInvoiceDto> invoiceTemplate;

    private final KafkaTemplate<String, OrderUpdateCardDto> orderUpdateCardKafkaTemplate;

    public void sendInitial(OrderInvoiceDto action) {
        sendInvoice(checkTopic, action);
    }

    public void sendCurrent(String actionId) {
        var action = service.findAction(actionId);
        switch (action.getStage()) {
            case CHECKING -> sendInvoice(checkTopic, mapper.toInvoice(action));
            case INVOICE_PENDING -> sendInvoice(invoiceTopic, mapper.toInvoice(action));
            case CARD_PENDING -> sendCardResult(mapper.toCard(action));
            case DONE -> { }
        }
    }

    @KafkaListener(
            topics = "${app.kafka.card-action-check-results:card-action-check-results}",
            groupId = "${app.kafka.retry-group-id}",
            containerFactory = "actionMessageKafkaListenerContainerFactory"
    )
    public void checked(BaseMessage response) {
        service.checked(response);
        sendCurrent(response.getOrderId());
    }

    @KafkaListener(
            topics = "${app.kafka.invoice-action-results:invoice-action-results}",
            groupId = "${app.kafka.retry-group-id}",
            containerFactory = "actionMessageKafkaListenerContainerFactory"
    )
    public void invoiceCompleted(BaseMessage response) {
        service.invoiceCompleted(response);
        sendCurrent(response.getOrderId());
    }

    @KafkaListener(
            topics = "${app.kafka.card-action-completed:card-action-completed}",
            groupId = "${app.kafka.retry-group-id}",
            containerFactory = "orderUpdateCardKafkaListenerContainerFactory"
    )
    public void cardCompleted(OrderUpdateCardDto response) { service.cardCompleted(response); }

    private void sendInvoice(String topic, OrderInvoiceDto dto) {
        await(invoiceTemplate.send(topic, dto.getProductId(), dto));
    }

    public void sendCardResult(OrderUpdateCardDto dto) {
        await(orderUpdateCardKafkaTemplate.send(cardTopic, dto.getCardId(), dto));
    }

    private void await(Future<?> send) {
        try { send.get(10, TimeUnit.SECONDS); }
        catch (InterruptedException ex) { Thread.currentThread().interrupt(); throw new IllegalStateException(ex); }
        catch (Exception ex) { throw new IllegalStateException(ex); }
    }
}
