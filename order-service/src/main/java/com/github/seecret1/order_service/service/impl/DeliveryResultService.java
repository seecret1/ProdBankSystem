package com.github.seecret1.order_service.service.impl;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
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
    private final OrderCardRepository repository;
    private final OrderCardManualMapper mapper;
    private final ObjectMapper objectMapper;
    private final OrderInvoiceRequestKafkaProducerService invoices;
    private final OrderMessageKafkaProducerService cards;
    private final KafkaProperties properties;

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Result(String status, String courierId) {}

    @Transactional
    public void process(BaseMessage message) {
        var result = objectMapper.convertValue(message.getData(), Result.class);
        boolean assigned = result != null && "ASSIGNED".equals(result.status());
        boolean rejected = result != null && "NOT_COURIER".equals(result.status());
        if ((!assigned && !rejected)
                || (assigned && (message.getStatus() != OrderStatus.SUCCESS
                || result.courierId() == null || result.courierId().isBlank()))
                || (rejected && message.getStatus() != OrderStatus.REJECTED)) {
            throw new IllegalArgumentException("Invalid delivery result");
        }
        var order = repository.findByIdForUpdate(message.getOrderId())
                .orElseThrow(() -> new EntityNotFoundException("Card order not found"));
        if (!Objects.equals(order.getTraceId(), message.getTraceId())
                || !Objects.equals(order.getUserId(), message.getUserId())
                || !order.requiresDelivery() || order.getOrderDelivery() == null) {
            throw new IllegalArgumentException("Delivery result does not match order");
        }
        String previous = order.getOrderDelivery().getResultStatus();
        if (previous != null && !previous.equals(result.status())) {
            throw new IllegalArgumentException("Conflicting delivery result");
        }
        if (assigned && previous != null) return;
        order.getOrderDelivery().setResultStatus(result.status());
        if (rejected) {
            order.setStatus(OrderStatus.REJECTED);
            order.setComment(message.getMessage());
            repository.save(order);
            cards.sendWithWait(properties.getCardsTopic(), mapper.toMessage(order));
            return;
        }
        if (order.getStatus() == OrderStatus.REJECTED || order.getStatus() == OrderStatus.ERROR
                || order.getInvoiceId() != null) return;
        order.setStatus(OrderStatus.PENDING);
        repository.save(order);
        invoices.sendWithWaitToInvoiceTopic(mapper.toInvoiceDto(mapper.toDto(order),
                InvoiceType.valueOf(order.getCardType().name()), order.getId()));
    }
}
