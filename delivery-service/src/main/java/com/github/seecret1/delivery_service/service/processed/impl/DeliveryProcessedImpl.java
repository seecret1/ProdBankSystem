package com.github.seecret1.delivery_service.service.processed.impl;

import com.github.seecret1.delivery_service.dto.BaseMessage;
import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.dto.order.OrderCardDeliveryDto;
import com.github.seecret1.delivery_service.entity.enums.OrderStatus;
import com.github.seecret1.delivery_service.exception.ActiveDeliveryExistsException;
import com.github.seecret1.delivery_service.exception.DeliveryException;
import com.github.seecret1.delivery_service.exception.NotActiveCouriers;
import com.github.seecret1.delivery_service.kafka.producer.DeliveryKafkaProducerService;
import com.github.seecret1.delivery_service.service.DeliveryService;
import com.github.seecret1.delivery_service.service.processed.DeliveryProcessed;
import com.github.seecret1.delivery_service.utils.PhoneUtils;
import jakarta.validation.ValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryProcessedImpl implements DeliveryProcessed {

    private final DeliveryService deliveryService;

    private final DeliveryKafkaProducerService producer;

    @Override
    public void process(OrderCardDeliveryDto event) {

        BaseMessage message = BaseMessage.builder()
                .traceId(event.getTraceId())
                .orderId(event.getOrderId())
                .userId(event.getUserId())
                .timestamp(Instant.now())
                .build();
        try {
            event.validate();
            checkPhone(event.getContactPhone());
            var deliveryResponse = deliveryService.create(event);

            producer.sendWithWait(result(message, deliveryResponse));

        } catch (ActiveDeliveryExistsException e) {
            log.warn("Delivery request rejected: {}", e.getMessage());
            producer.sendWithWait(rejection(message, e.getMessage()));
        } catch (ValidationException | DeliveryException e) {
            log.warn("Invalid delivery request: {}", e.getMessage());
            producer.sendWithWait(rejection(message, e.getMessage()));
        } catch (Exception e) {
            log.error("Error create delivery: {}", e.getMessage());
            throw e;
        }
    }

    private BaseMessage result(BaseMessage message, DeliveryResponse delivery) {
        message.setProductId(delivery.getDeliveryId());
        boolean assigned = delivery.getCourierId() != null && !delivery.getCourierId().isBlank();
        message.setStatus(assigned ? OrderStatus.SUCCESS : OrderStatus.REJECTED);
        message.setMessage(assigned ? "Courier assigned" : new NotActiveCouriers().getMessage());
        return message;
    }

    private BaseMessage rejection(BaseMessage message, String errorMessage) {
        message.setStatus(OrderStatus.REJECTED);
        message.setMessage(errorMessage);
        return message;
    }

    private void checkPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            throw new DeliveryException("Phone must not be blank");
        }
        String cleaned = PhoneUtils.cleanPhoneNumber(phone);
        if (cleaned.length() < 10 || cleaned.length() > 15) {
            throw new DeliveryException("Invalid phone number: %s", phone);
        }
    }
}
