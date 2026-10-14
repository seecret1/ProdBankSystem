package com.github.seecret1.order_service.service.impl;

import com.github.seecret1.order_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.dto.card.OrderCardDto;
import com.github.seecret1.order_service.dto.invoice.OrderInvoiceDto;
import com.github.seecret1.order_service.entity.OrderCard;
import com.github.seecret1.order_service.entity.enums.CardType;
import com.github.seecret1.order_service.entity.enums.InvoiceType;
import com.github.seecret1.order_service.entity.enums.OrderStatus;
import com.github.seecret1.order_service.kafka.producer.OrderInvoiceRequestKafkaProducerService;
import com.github.seecret1.order_service.kafka.producer.OrderMessageKafkaProducerService;
import com.github.seecret1.order_service.mapper.OrderCardManualMapper;
import com.github.seecret1.order_service.repository.OrderCardRepository;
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
public class OrderCardMessageServiceImpl implements OrderMessagesService<OrderCardDto> {

    private final OrderMessageKafkaProducerService orderMessageKafkaProducerService;

    private final OrderInvoiceRequestKafkaProducerService orderInvoiceRequestKafkaProducerService;

    private final OrderCardManualMapper orderCardMapper;

    private final OrderCardRepository orderCardRepository;

    private final KafkaProperties kafkaProperties;

    @Override
    public OrderInvoiceDto saveOrder(OrderCardDto message) {
        var order = orderCardMapper.toEntity(message, OrderStatus.PENDING);
        var savedOrder = orderCardRepository.save(order);
        var invoice = orderCardMapper.toInvoiceDto(
                message,
                getInvoiceTypeByCardType(message.getCardType()),
                savedOrder.getId()
        );
        orderInvoiceRequestKafkaProducerService.sendWithWaitToRequestInvoiceTopic(invoice);
        return invoice;
    }

    @Override
    public void processingError(OrderCardDto event, Exception ex) {
        OrderCard errorOrder = orderCardMapper.toEntity(event, OrderStatus.ERROR);
        errorOrder.setComment("Error: " + ex.getMessage());
        orderCardRepository.save(errorOrder);
        BaseMessage message = orderCardMapper.toMessage(errorOrder);
        orderMessageKafkaProducerService.sendWithWait(kafkaProperties.getCardsTopic(), message);
    }

    private InvoiceType getInvoiceTypeByCardType(CardType cardType) {
        return switch (cardType) {
            case CREDIT -> InvoiceType.CREDIT;
            case DEBIT -> InvoiceType.DEBIT;
            case DEBIT_PERSONAL -> InvoiceType.DEBIT_PERSONAL;
        };
    }
}
