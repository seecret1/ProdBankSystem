package com.github.seecret1.order_service.service.impl;

import com.github.seecret1.order_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.order_service.dto.card.OrderCardDto;
import com.github.seecret1.order_service.dto.office.OfficeResponse;
import com.github.seecret1.order_service.dto.user.PersonInfo;
import com.github.seecret1.order_service.entity.OrderCard;
import com.github.seecret1.order_service.entity.enums.CardReceivingMethod;
import com.github.seecret1.order_service.entity.enums.CardType;
import com.github.seecret1.order_service.entity.enums.InvoiceType;
import com.github.seecret1.order_service.entity.enums.OrderStatus;
import com.github.seecret1.order_service.feign.OfficeServiceFeignClient;
import com.github.seecret1.order_service.feign.UserServiceFeignClient;
import com.github.seecret1.order_service.kafka.producer.OrderInvoiceRequestKafkaProducerService;
import com.github.seecret1.order_service.kafka.producer.OrderMessageKafkaProducerService;
import com.github.seecret1.order_service.mapper.OrderCardManualMapper;
import com.github.seecret1.order_service.repository.OrderCardRepository;
import com.github.seecret1.order_service.service.OrderCardProcessingService;
import com.github.seecret1.order_service.service.processed.OrderCardDeliveryService;
import com.github.seecret1.order_service.utils.OrderValidateUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderCardProcessingServiceImpl implements OrderCardProcessingService<OrderCardDto> {

    private final OrderInvoiceRequestKafkaProducerService orderInvoiceRequestKafkaProducerService;

    private final OrderMessageKafkaProducerService orderMessageKafkaProducerService;

    private final OrderCardDeliveryService orderCardDeliveryService;

    private final KafkaProperties kafkaProperties;

    private final OrderCardRepository orderCardRepository;

    private final UserServiceFeignClient userServiceFeignClient;

    private final OfficeServiceFeignClient officeServiceFeignClient;

    private final OrderCardManualMapper orderCardMapper;

    @Override
    @Transactional(isolation = Isolation.REPEATABLE_READ) //TODO: добавить метрики
    public void createOrder(OrderCardDto event) {

        // TODO: добавить отправку сообщения через notification-service
        try {
            var personInfo = userServiceFeignClient.getPersonInfo(event.getUserId());
            OrderCard order = orderCardRepository.findByTraceId(event.getTraceId());
            order = userValidate(order, personInfo, event);

            if (order.getStatus() == OrderStatus.REJECTED) {
                sendMessage(order);
                return;
            }

            var savedOrder = processReceivingMethod(order, event, personInfo);
            orderCardRepository.save(savedOrder);
            if (savedOrder.getStatus() == OrderStatus.REJECTED) {
                sendMessage(savedOrder);
                return;
            }
            orderInvoiceRequestKafkaProducerService.sendWithWaitToInvoiceTopic(
                    orderCardMapper.toInvoiceDto(
                            event,
                            getInvoiceType(event.getCardType()),
                            savedOrder.getId()
                    )
            );
            log.info("Created order with status: {}", order.getStatus());
        } catch (Exception ex) {
            log.error("Error creating order: traceId={}, error={}", event.getTraceId(), ex.getMessage(), ex);
            OrderCard errorOrder = orderCardMapper.toEntity(event, OrderStatus.ERROR);
            errorOrder.setComment("Error: " + ex.getMessage());
            errorOrder = orderCardRepository.save(errorOrder);
            sendMessage(errorOrder);
        }
    }

    private InvoiceType getInvoiceType(CardType cardType) {
        return switch (cardType) {
            case DEBIT -> InvoiceType.DEBIT;
            case DEBIT_PERSONAL -> InvoiceType.DEBIT_PERSONAL;
            case CREDIT -> InvoiceType.CREDIT;
        };
    }

    private OrderCard userValidate(OrderCard order, PersonInfo personInfo, OrderCardDto event) {
        if (!OrderValidateUtils.validateCard(personInfo, event)) {
            log.error("TraceId={}, Order card: {} not validate", event.getTraceId(), event.getCardId());
            order.setStatus(OrderStatus.REJECTED);
            event.setComment("Order card not validate");
            return orderCardRepository.save(order);
        }
        return order;
    }

    private OrderCard processReceivingMethod(OrderCard order, OrderCardDto event, PersonInfo personInfo) {
        String city = event.getDeliveryRequest() != null
                ? event.getDeliveryRequest().address().city()
                : personInfo.address().city();

        switch (event.getCardReceivingMethod()) {
            case OFFICE:
                return processOfficeMethod(city, order, event, personInfo);
            case DELIVERY_COURIER:
                return orderCardDeliveryService.processDeliveryCourierMethod(order, event, personInfo, false);
            case DIGITAL:
                return processDigitalMethod(order, personInfo);
            default:
                // TODO: добавить автоматическую обработку в card-service для retry заказа
                log.error("Unsupported card receiving method: {}", event.getCardReceivingMethod());
                order.setStatus(OrderStatus.REJECTED);
                order.setComment("Unsupported card receiving method: " + event.getCardReceivingMethod());
                return order;
        }
    }

    private OrderCard processOfficeMethod(
            String city,
            OrderCard order,
            OrderCardDto event,
            PersonInfo personInfo
    ) {
        CardType cardType = event.getCardType();
        switch (cardType) {
            case DEBIT:
                return processCard(city, order);
            case DEBIT_PERSONAL:
                OrderCard newOrder = processCard(city, order);
                if (newOrder.getStatus() == OrderStatus.REJECTED) return newOrder;
                orderCardDeliveryService.processDeliveryCourierMethod(newOrder, event, personInfo, true);
                return newOrder;
            case CREDIT:
                return processCard(city, order);
            default:
                log.error("Unsupported card type: {}", cardType);
                order.setStatus(OrderStatus.REJECTED);
                order.setComment("Unsupported card type: " + cardType);
                return order;
        }
    }

    private OrderCard processDigitalMethod(
            OrderCard order,
            PersonInfo personInfo
    ) {
        if (personInfo.contactPhone() == null) {
            order.setStatus(OrderStatus.REJECTED);
            order.setComment("Contact phone must be set!");
            return order;
        }
        order.setStatus(OrderStatus.SUCCESS);
        order.setComment("Digital card successfully issued and activated");
        return order;
    }

    private OrderCard processCard(String city, OrderCard order) {
        var offices = officeServiceFeignClient.findOfficeByCity(city);
        return processInOffice(offices, city, order);
    }

    private OrderCard processInOffice(List<OfficeResponse> offices, String city, OrderCard order) {
        var activeOffices = offices.stream()
                .filter(office -> office != null && office.active())
                .toList();
        if (activeOffices.isEmpty()) {
            String message = String.format("Not active offices in your city: %s", city);
            log.info(message);
            order.setStatus(OrderStatus.REJECTED);
            order.setComment(message);
            return order;
        }
        order.setStatus(OrderStatus.SUCCESS);
        order.setComment("Successfully create card");
        return order;
    }

    private void sendMessage(OrderCard order) {
        var message = orderCardMapper.toMessage(order);
        orderMessageKafkaProducerService.sendWithWait(kafkaProperties.getCardsTopic(), message);
    }
}
