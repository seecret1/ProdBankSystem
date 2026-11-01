package com.github.seecret1.order_service.service.impl;

import com.github.seecret1.order_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.entity.enums.InvoiceType;
import com.github.seecret1.order_service.entity.enums.OrderStatus;
import com.github.seecret1.order_service.kafka.producer.OrderInvoiceRequestKafkaProducerService;
import com.github.seecret1.order_service.kafka.producer.OrderMessageKafkaProducerService;
import com.github.seecret1.order_service.mapper.OrderCardManualMapper;
import com.github.seecret1.order_service.repository.OrderCardRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class DeliveryResultService {

    private final OrderCardRepository orderCardRepository;

    private final OrderCardManualMapper orderCardMapper;

    private final OrderInvoiceRequestKafkaProducerService orderInvoiceRequestKafkaProducerService;

    private final OrderMessageKafkaProducerService orderMessageKafkaProducerService;

    private final KafkaProperties properties;

    @Transactional
    public void process(BaseMessage message) {
        OrderStatus deliveryStatus = message.getStatus();
        boolean rejected = deliveryStatus == OrderStatus.REJECTED;

        var order = orderCardRepository.findByIdForUpdate(message.getOrderId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Card order not found"
                ));

        if (!Objects.equals(order.getTraceId(), message.getTraceId())
                || !Objects.equals(order.getUserId(), message.getUserId())
                || !order.requiresDelivery() || order.getOrderDelivery() == null) {
            throw new IllegalArgumentException("Delivery result does not match order");
        }

        String previous = order.getOrderDelivery().getResultStatus();

        if (previous != null && !previous.equals(deliveryStatus.name())) {
            throw new IllegalArgumentException("Conflicting delivery result");
        }
        if (previous != null) return;

        order.getOrderDelivery().setResultStatus(deliveryStatus.name());
        if (rejected) {
            order.setStatus(OrderStatus.REJECTED);
            order.setComment(message.getMessage());
            orderCardRepository.save(order);
            orderMessageKafkaProducerService.sendWithWait(properties.getCardsTopic(), orderCardMapper.toMessage(order));
            return;
        }
        if (order.getStatus() == OrderStatus.REJECTED
                || order.getStatus() == OrderStatus.ERROR
                || order.getInvoiceId() != null) {
            return;
        }
        order.setStatus(OrderStatus.PENDING);
        orderCardRepository.save(order);
        orderInvoiceRequestKafkaProducerService.sendWithWaitToInvoiceTopic(
                orderCardMapper.toInvoiceDto(
                        orderCardMapper.toDto(order),
                        InvoiceType.valueOf(order.getCardType().name()),
                        order.getId()
                )
        );
    }
}
