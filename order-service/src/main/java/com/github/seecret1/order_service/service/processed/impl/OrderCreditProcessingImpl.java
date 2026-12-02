package com.github.seecret1.order_service.service.processed.impl;

import com.github.seecret1.order_service.config.CreditLimitsConfig;
import com.github.seecret1.order_service.dto.credit.OrderCreditDto;
import com.github.seecret1.order_service.exception.CreditLimitExceededException;
import com.github.seecret1.order_service.service.OrderMessagesService;
import com.github.seecret1.order_service.service.processed.OrderProcessing;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderCreditProcessingImpl implements OrderProcessing<OrderCreditDto> {

    private final OrderMessagesService<OrderCreditDto> orderMessagesService;

    private final CreditLimitsConfig creditLimitsConfig;

    //TODO: добавить метрики
    @Override
    @CacheEvict(value = {"orderCardById", "orderCreditById"}, allEntries = true)
    public void processOrder(OrderCreditDto event) {
        try {
            event.validate();
            validateCreditLimit(event);

            var invoice = orderMessagesService.saveOrder(event);
            log.debug("Sending request in invoice-service: {}", invoice);

        } catch (Exception ex) { //TODO: выбрасывать в Prometheus
            log.error("Error processing order: traceId={}, error={}", event.getTraceId(), ex.getMessage(), ex);
            orderMessagesService.processingError(event, ex);
        }
    }

    private void validateCreditLimit(OrderCreditDto event) {
        if (creditLimitsConfig.getMaxLimit() == null) {
            throw new IllegalStateException("Maximum credit limit is not configured");
        }
        if (event.getCreditLimit().compareTo(creditLimitsConfig.getMaxLimit()) > 0) {
            throw new CreditLimitExceededException(
                    "Requested credit limit %s exceeds maximum allowed limit %s"
                            .formatted(event.getCreditLimit(), creditLimitsConfig.getMaxLimit())
            );
        }
    }
}
