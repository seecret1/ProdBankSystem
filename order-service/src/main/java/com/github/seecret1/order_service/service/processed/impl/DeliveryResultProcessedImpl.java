package com.github.seecret1.order_service.service.processed.impl;

import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.entity.enums.OrderStatus;
import com.github.seecret1.order_service.service.impl.DeliveryResultService;
import com.github.seecret1.order_service.service.processed.DeliveryResultProcessed;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryResultProcessedImpl implements DeliveryResultProcessed {

    private final DeliveryResultService deliveryResultService;

    @Override
    @CacheEvict(value = "orderCardById", allEntries = true)
    public void processDelivery(BaseMessage message) {
        validateEnvelope(message);

        OrderStatus status = message.getStatus();
        if (status == OrderStatus.SUCCESS) {
            requireNotBlank(message.getProductId(), "Delivery ID must be set for successful result");
        } else if (status == OrderStatus.REJECTED) {
            requireNotBlank(message.getMessage(), "Rejection reason must be set");
        } else {
            throw new IllegalArgumentException("Invalid delivery result status");
        }

        deliveryResultService.process(message);
    }

    private void validateEnvelope(BaseMessage message) {
        if (message == null) {
            throw new IllegalArgumentException("Delivery result must not be null");
        }
        requireNotBlank(message.getTraceId(), "Trace ID must be set");
        requireNotBlank(message.getOrderId(), "Order ID must be set");
        requireNotBlank(message.getUserId(), "User ID must be set");
    }

    private void requireNotBlank(String value, String errorMessage) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(errorMessage);
        }
    }
}
