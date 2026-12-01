package com.github.seecret1.cardservice.service.processing;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.cardservice.dto.order.OrderStatus;
import com.github.seecret1.cardservice.dto.order.message.BaseMessage;
import com.github.seecret1.cardservice.dto.order.message.OrderCardResponse;
import com.github.seecret1.cardservice.service.CardService;
import com.github.seecret1.cardservice.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderProcessingServiceImpl implements OrderProcessingService {

    private final NotificationService notificationService;

    private final CardService service;

    private final ObjectMapper objectMapper;

    @Override
    public void orderProcessing(BaseMessage order) {
        String cardId = order.getProductId();
        OrderStatus status = order.getStatus();

        log.info("Processing order with status: {} for card: {}", status, cardId);

        switch (status) {
            case SUCCESS:
                OrderCardResponse orderCardResponse = objectMapper.convertValue(
                        order.getData(),
                        OrderCardResponse.class
                );
                if (orderCardResponse.getInvoiceId() == null || orderCardResponse.getInvoiceId().isBlank()) {
                    throw new IllegalArgumentException("Successful card order must contain invoiceId");
                }
                log.info("Order Card Response: {}", orderCardResponse);
                service.activateCard(cardId, orderCardResponse.getInvoiceId());
                break;

            case PENDING:
                // TODO: Добавить работу с retry топиком
                return;

            case REJECTED:
                service.rejectCard(cardId);
                break;

            case ERROR:
//                kafkaSenderDlt.sendMessageInDlt(order); TODO: заретраить
                break;

            default:
                log.warn("Unknown order status: {} for order: {}", status, order.getOrderId());
                break;
        }
        notificationService.sendNotification(order);
    }
}
