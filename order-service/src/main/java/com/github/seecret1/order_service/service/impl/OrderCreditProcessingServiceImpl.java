package com.github.seecret1.order_service.service.impl;

import com.github.seecret1.order_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.order_service.dto.credit.OrderCreditDto;
import com.github.seecret1.order_service.dto.user.PersonInfo;
import com.github.seecret1.order_service.entity.OrderCredit;
import com.github.seecret1.order_service.entity.enums.OrderStatus;
import com.github.seecret1.order_service.feign.UserServiceFeignClient;
import com.github.seecret1.order_service.kafka.producer.OrderInvoiceRequestKafkaProducerService;
import com.github.seecret1.order_service.kafka.producer.OrderMessageKafkaProducerService;
import com.github.seecret1.order_service.mapper.OrderCreditManualMapper;
import com.github.seecret1.order_service.repository.OrderCreditRepository;
import com.github.seecret1.order_service.service.OrderCardProcessingService;
import com.github.seecret1.order_service.utils.OrderValidateUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderCreditProcessingServiceImpl implements OrderCardProcessingService<OrderCreditDto> {

    private final OrderInvoiceRequestKafkaProducerService orderInvoiceRequestKafkaProducerService;

    private final OrderMessageKafkaProducerService orderMessageKafkaProducerService;

    private final KafkaProperties kafkaProperties;

    private final OrderCreditRepository orderCreditRepository;

    private final UserServiceFeignClient userServiceFeignClient;

    private final OrderCreditManualMapper orderCreditMapper;

    @Override
    @Transactional(isolation = Isolation.REPEATABLE_READ) //TODO: добавить метрики
    public void createOrder(OrderCreditDto event) {

        // TODO: добавить отправку сообщения через notification-service
        try {
            var personInfo = userServiceFeignClient.getPersonInfo(event.getUserId());
            OrderCredit order = orderCreditRepository.findByTraceId(event.getTraceId());
            order = userValidate(order, personInfo, event);

            if (order.getStatus() == OrderStatus.REJECTED) {
                sendMessage(order);
                return;
            }

            orderInvoiceRequestKafkaProducerService.sendWithWaitToInvoiceTopic(orderCreditMapper.toInvoiceDto(event, order.getId()));
        } catch (Exception ex) {
            log.error("Error creating order: traceId={}, error={}", event.getTraceId(), ex.getMessage(), ex);
            OrderCredit errorOrder = orderCreditRepository.findByTraceId(event.getTraceId());
            if (errorOrder == null) {
                errorOrder = orderCreditMapper.toEntity(event, OrderStatus.ERROR);
            } else {
                errorOrder.setStatus(OrderStatus.ERROR);
            }
            errorOrder.setComment("Error: " + ex.getMessage());
            errorOrder = orderCreditRepository.save(errorOrder);
            sendMessage(errorOrder);
        }
    }

    private OrderCredit userValidate(OrderCredit order, PersonInfo personInfo, OrderCreditDto event) {
        if (!OrderValidateUtils.validateCard(personInfo, event)) {
            log.error("TraceId={}, Order card: {} not validate", event.getTraceId(), event.getCreditId());
            order.setStatus(OrderStatus.REJECTED);
            event.setComment("Order card not validate");
            return orderCreditRepository.save(order);
        }
        return order;
    }

    private void sendMessage(OrderCredit order) {
        var message = orderCreditMapper.toMessage(order);
        orderMessageKafkaProducerService.sendWithWait(kafkaProperties.getCreditsTopic(), message);
    }
}
