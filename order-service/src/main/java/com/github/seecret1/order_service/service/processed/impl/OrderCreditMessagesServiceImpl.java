package com.github.seecret1.order_service.service.processed.impl;

import com.github.seecret1.order_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.dto.credit.OrderCreditDto;
import com.github.seecret1.order_service.dto.invoice.OrderInvoiceDto;
import com.github.seecret1.order_service.entity.OrderCredit;
import com.github.seecret1.order_service.entity.enums.OrderStatus;
import com.github.seecret1.order_service.exception.CreditLimitExceededException;
import com.github.seecret1.order_service.kafka.producer.OrderInvoiceRequestKafkaProducerService;
import com.github.seecret1.order_service.kafka.producer.OrderMessageKafkaProducerService;
import com.github.seecret1.order_service.mapper.OrderCreditManualMapper;
import com.github.seecret1.order_service.repository.OrderCreditRepository;
import com.github.seecret1.order_service.service.OrderMessagesService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class OrderCreditMessagesServiceImpl implements OrderMessagesService<OrderCreditDto> {

    private final OrderInvoiceRequestKafkaProducerService orderInvoiceRequestKafkaProducerService;

    private final OrderMessageKafkaProducerService orderMessageKafkaProducerService;

    private final KafkaProperties kafkaProperties;

    private final OrderCreditRepository orderCreditRepository;

    private final OrderCreditManualMapper mapper;

    @Override
    public OrderInvoiceDto saveOrder(OrderCreditDto message) {
        var order = mapper.toEntity(message, OrderStatus.PENDING);
        var savedOrder = orderCreditRepository.save(order);
        var invoice = mapper.toInvoiceDto(message, savedOrder.getId());
        orderInvoiceRequestKafkaProducerService.sendWithWaitToRequestInvoiceTopic(invoice);
        return invoice;
    }

    @Override
    public void processingError(OrderCreditDto event, Exception ex) {
        OrderStatus status = ex instanceof CreditLimitExceededException
                ? OrderStatus.REJECTED
                : OrderStatus.ERROR;
        OrderCredit errorOrder = mapper.toEntity(event, status);
        errorOrder.setComment("Error: " + ex.getMessage());
        orderCreditRepository.save(errorOrder);
        BaseMessage message = mapper.toMessage(errorOrder);
        orderMessageKafkaProducerService.sendWithWait(kafkaProperties.getCreditsTopic(), message);
    }
}
