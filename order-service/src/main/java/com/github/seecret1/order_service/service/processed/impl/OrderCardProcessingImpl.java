package com.github.seecret1.order_service.service.processed.impl;

import com.github.seecret1.order_service.dto.card.OrderCardDto;
import com.github.seecret1.order_service.service.OrderMessagesService;
import com.github.seecret1.order_service.service.processed.OrderProcessing;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderCardProcessingImpl implements OrderProcessing<OrderCardDto> {

    private final OrderMessagesService<OrderCardDto> orderMessagesService;

    //TODO: добавить метрики
    @Override
    @CacheEvict(value = {"orderCardById", "orderCreditById"}, allEntries = true)
    public void processOrder(OrderCardDto event) {
        try {
            event.validate();
            var invoice = orderMessagesService.saveOrder(event);
            log.debug("Sending request in invoice-service: {}", invoice);

        } catch (Exception ex) { //TODO: выбрасывать в Prometheus
            log.error("Error processing order: traceId={}, error={}", event.getTraceId(), ex.getMessage(), ex);
            orderMessagesService.processingError(event, ex);
        }
    }
}
