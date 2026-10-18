package com.github.seecret1.order_service.service.impl;

import com.github.seecret1.order_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.dto.card.OrderCardDto;
import com.github.seecret1.order_service.dto.credit.OrderCreditDto;
import com.github.seecret1.order_service.dto.invoice.InvoiceResponse;
import com.github.seecret1.order_service.entity.BaseOrderEntity;
import com.github.seecret1.order_service.entity.OrderCard;
import com.github.seecret1.order_service.entity.OrderCredit;
import com.github.seecret1.order_service.entity.enums.InvoiceStatus;
import com.github.seecret1.order_service.entity.enums.MessageAuthor;
import com.github.seecret1.order_service.entity.enums.OrderStatus;
import com.github.seecret1.order_service.entity.enums.OrderType;
import com.github.seecret1.order_service.kafka.producer.OrderInnerRequestKafkaProducerService;
import com.github.seecret1.order_service.kafka.producer.OrderMessageKafkaProducerService;
import com.github.seecret1.order_service.mapper.OrderCardManualMapper;
import com.github.seecret1.order_service.mapper.OrderCreditManualMapper;
import com.github.seecret1.order_service.repository.OrderCardRepository;
import com.github.seecret1.order_service.repository.OrderCreditRepository;
import com.github.seecret1.order_service.service.OrderBaseMessageService;
import com.github.seecret1.order_service.service.OrderService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class OrderBaseMessageServiceImpl implements OrderBaseMessageService {

    private final OrderInnerRequestKafkaProducerService<OrderCardDto> debitDtoOrderInnerRequestKafkaProducerService;
    private final OrderInnerRequestKafkaProducerService<OrderCreditDto> creditDtoOrderInnerRequestKafkaProducerService;

    private final OrderMessageKafkaProducerService orderMessageKafkaProducerService;

    private final KafkaProperties kafkaProperties;

    private final OrderService orderService;

    private final OrderCardRepository orderCardRepository;

    private final OrderCreditRepository orderCreditRepository;

    private final OrderCardManualMapper orderCardMapper;

    private final OrderCreditManualMapper orderCreditMapper;

    @Override
    public void processingInvoice(BaseMessage message, List<InvoiceResponse> invoiceResponses) {

        if (invoiceResponses.isEmpty() && message.getStatus() != OrderStatus.REJECTED) {
            pushToInnerTopic(message);
            log.debug("Invoice response is empty. Send message with inner topic");
            return;
        }

        String topic = getTopicNameByOrderType(message);

        for (var invoice : invoiceResponses) {
            String rejectionReason = null;

            if (Boolean.TRUE.equals(invoice.deleted())) {
                rejectionReason = "Invoice is deleted";
            }
            //TODO: добавить проверку на то, что пользователю заблокировали карту, а не он сам
//            else if (invoice.status() != InvoiceStatus.ACTIVE) {
//                rejectionReason = "Invoice is not active";
//            }
            else if (invoice.balance() == null) {
                rejectionReason = "Invoice balance is missing";
            } else if (invoice.balance().compareTo(BigDecimal.ZERO) < 0) {
                rejectionReason = "Invoice has negative balance";
            }

            if (rejectionReason != null) {
                message.setStatus(OrderStatus.REJECTED);
                message.setMessage(rejectionReason);
                break;
            }
        }

        if (message.getStatus() == OrderStatus.REJECTED) {
            if (!isCreditOrder(message)) {
                var order = orderCardRepository.findByIdForUpdate(message.getOrderId())
                        .orElseThrow(() -> new EntityNotFoundException("Card order not found"));
                if (!Objects.equals(message.getTraceId(), order.getTraceId())) {
                    throw new IllegalArgumentException("Card order traceId mismatch");
                }
                if (order.getStatus() == OrderStatus.SUCCESS) return;
                order.setStatus(OrderStatus.REJECTED);
                order.setComment(message.getMessage());
                orderCardRepository.save(order);
                message = orderCardMapper.toMessage(order);
            }
            orderMessageKafkaProducerService.sendWithWait(topic, message);
            log.debug("Rejected create card. Send message with cards topic");
            return;
        }

        pushToInnerTopic(message);
        log.debug("Send message with inner topic");
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void processingResponseInService(BaseMessage message) {

        if (isCreditOrder(message)) {
            log.info("Processing credit invoice");
            var order = orderService.findCreditById(message.getOrderId());
            processCredit(message, order);
        }
        else {
            log.info("Processing card invoice");
            var order = orderCardRepository.findByIdForUpdate(message.getOrderId())
                    .orElseThrow(() -> new EntityNotFoundException("Card order not found"));
            processCard(message, order);
        }
    }

    private void processCard(BaseMessage message, OrderCard order) {
        if (message.getTraceId().equals(order.getTraceId())) {
            if (order.getStatus() == OrderStatus.REJECTED || order.getStatus() == OrderStatus.ERROR) return;
            if (order.requiresDelivery() && (order.getOrderDelivery() == null
                    || !"ASSIGNED".equals(order.getOrderDelivery().getResultStatus()))) {
                throw new IllegalStateException("Invoice response arrived before courier assignment");
            }
            order.setStatus(message.getStatus());
            order.setInvoiceId(message.getProductId());
            orderCardRepository.save(order);
            message.setData(orderCardMapper.toResponse(order));
            message.setProductId(order.getCardId());
            orderMessageKafkaProducerService.sendWithWait(kafkaProperties.getCardsTopic(), message);
            log.debug("Setting invoiceId={} in order card", message.getProductId());
            log.info("Body status: {}", order.getStatus());
        }
        else {
            loggingError(message, order);
        }
    }

    private void processCredit(BaseMessage message, OrderCredit order) {
        if (message.getTraceId().equals(order.getTraceId())) {
            order.setInvoiceId(message.getProductId());
            order.setStatus(message.getStatus());
            orderCreditRepository.save(order);
            message.setData(orderCreditMapper.toResponse(order));
            message.setProductId(order.getCreditId());
            orderMessageKafkaProducerService.sendWithWait(kafkaProperties.getCreditsTopic(), message);
            log.debug("Setting invoiceId={} in order credit", message.getProductId());
            log.info("Body status: {}", order.getStatus());
        }
        else {
            loggingError(message, order);
        }
    }

    private void pushToInnerTopic(BaseMessage message) {
        String orderId = message.getOrderId();
        if (isCreditOrder(message)) {
            log.info("Find credit order by ID: {}", orderId); //TODO: перевести в debug
            var order = orderCreditRepository.findById(orderId)
                    .orElseThrow(() -> new EntityNotFoundException("Order not found: " + orderId));
            creditDtoOrderInnerRequestKafkaProducerService.sendWithWait(orderCreditMapper.toDto(order));
        } else {
            log.info("Find card order by ID: {}", orderId); //TODO: перевести в debug
            var order = orderCardRepository.findById(orderId)
                    .orElseThrow(() -> new EntityNotFoundException("Order not found: " + orderId));
            debitDtoOrderInnerRequestKafkaProducerService.sendWithWait(orderCardMapper.toDto(order));
        }
    }

    private String getTopicNameByOrderType(BaseMessage message) {
        return isCreditOrder(message) ? kafkaProperties.getCreditsTopic() : kafkaProperties.getCardsTopic();
    }

    private boolean isCreditOrder(BaseMessage message) {
        // Older invoice-service messages only identify the invoice type.
        return message.getOrderType() != null
                ? message.getOrderType() == OrderType.CREDIT
                : message.getAuthor() == MessageAuthor.CREDIT;
    }

    private static <T extends BaseOrderEntity> void loggingError(BaseMessage message, T order) {
        log.error("Message not processed: traceId={}, Order traceId={}",
                message.getTraceId(), order.getTraceId());
    }
}
