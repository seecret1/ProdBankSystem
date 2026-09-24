package com.github.seecret1.order_service.service.processed.impl;

import com.github.seecret1.order_service.dto.credit.OrderCreditDto;
import com.github.seecret1.order_service.service.OrderMessagesService;
import com.github.seecret1.order_service.service.processed.OrderProcessing;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderCreditProcessingImpl implements OrderProcessing<OrderCreditDto> {

    private final OrderMessagesService<OrderCreditDto> orderMessagesService;

    //TODO: добавить метрики
    @Override
    public void processOrder(OrderCreditDto event) {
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
