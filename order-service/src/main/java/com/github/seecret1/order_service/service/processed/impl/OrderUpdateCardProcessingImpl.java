package com.github.seecret1.order_service.service.processed.impl;

import com.github.seecret1.order_service.dto.card.OrderUpdateCardDto;
import com.github.seecret1.order_service.service.impl.OrderUpdateCardServiceImpl;
import com.github.seecret1.order_service.kafka.CardActionMessaging;
import com.github.seecret1.order_service.service.processed.OrderProcessing;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderUpdateCardProcessingImpl implements OrderProcessing<OrderUpdateCardDto> {

    private final OrderUpdateCardServiceImpl orderMessagesService;

    private final CardActionMessaging messaging;

    @Override
    @CacheEvict(value = "orderCardById", allEntries = true)
    public void processOrder(OrderUpdateCardDto event) {
        try {
            event.validate();
            var action = orderMessagesService.saveOrder(event);
            messaging.sendInitial(action);
            log.debug("Card action sent: traceId={}, cardId={}", event.getTraceId(), event.getCardId());
        } catch (Exception ex) {
            try {
                orderMessagesService.processingError(event, ex);
            } catch (Exception updateError) {
                ex.addSuppressed(updateError);
            }
            log.error("Card action processing failed: traceId={}", event.getTraceId(), ex);
            throw ex;
        }
    }
}
