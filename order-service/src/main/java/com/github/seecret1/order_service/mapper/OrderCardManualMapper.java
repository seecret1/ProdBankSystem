package com.github.seecret1.order_service.mapper;

import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.dto.card.CardDeliveryRequest;
import com.github.seecret1.order_service.dto.card.OrderCardDto;
import com.github.seecret1.order_service.dto.invoice.OrderInvoiceResponse;
import com.github.seecret1.order_service.dto.delivery.OrderCardDeliveryDto;
import com.github.seecret1.order_service.dto.invoice.OrderInvoiceDto;
import com.github.seecret1.order_service.dto.user.FullNameDto;
import com.github.seecret1.order_service.entity.FullName;
import com.github.seecret1.order_service.entity.OrderCard;
import com.github.seecret1.order_service.entity.OrderDelivery;
import com.github.seecret1.order_service.entity.enums.InvoiceType;
import com.github.seecret1.order_service.entity.enums.OrderStatus;
import com.github.seecret1.order_service.entity.enums.OrderType;
import com.github.seecret1.order_service.entity.enums.PersonType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class OrderCardManualMapper {

    private final AddressManualMapper addressMapper;

    public OrderCard toEntity(OrderCardDto event, OrderStatus status) {
        return OrderCard.builder()
                .traceId(event.getTraceId())
                .userId(event.getUserId())
                .cardId(event.getCardId())
                .cardType(event.getCardType())
                .status(status)
                .cardReceivingMethod(event.getCardReceivingMethod())
                .orderDelivery(event.getDeliveryRequest() != null ? toCardDelivery(event.getDeliveryRequest()) : null)
                .comment(event.getComment())
                .requestTimestamp(event.getCreatedAt())
                .balance(event.getBalance())
                .currency(event.getCurrency())
                .deleted(false)
                .build();
    }

    public OrderDelivery toOrderCardDelivery(
            OrderCardDeliveryDto dto
    ) {
        var delivery = new OrderDelivery();
        updateOrderCardDelivery(delivery, dto);
        return delivery;
    }

    public void updateOrderCardDelivery(OrderDelivery delivery, OrderCardDeliveryDto dto) {
        delivery.setPlannedDeliveryTime(dto.getPlannedDeliveryTime());
        if (delivery.getOriginalAddress() == null) {
            delivery.setOriginalAddress(addressMapper.toAddress(dto.getOriginAddress()));
        } else {
            addressMapper.updateAddress(delivery.getOriginalAddress(), dto.getOriginAddress());
        }
        if (delivery.getDestinationAddress() == null) {
            delivery.setDestinationAddress(addressMapper.toAddress(dto.getDestinationAddress()));
        } else {
            addressMapper.updateAddress(delivery.getDestinationAddress(), dto.getDestinationAddress());
        }
        delivery.setFullName(toFullName(dto.getFullName()));
        delivery.setContactPhone(dto.getContactPhone());
        delivery.setPersonType(dto.getPersonType());
        delivery.setOfficeId(dto.getOfficeId());
    }

    private FullName toFullName(FullNameDto dto) {
        return new FullName(dto.getFirstName(), dto.getLastName(), dto.getMiddleName());
    }

    public OrderInvoiceDto toInvoiceDto(
            OrderCardDto event,
            InvoiceType invoiceType,
            String orderId
    ) {
        return OrderInvoiceDto.builder()
                .invoiceType(invoiceType)
                .traceId(event.getTraceId())
                .userId(event.getUserId())
                .productId(event.getCardId())
                .productType(event.getCardType().toString())
                .orderId(orderId)
                .orderType(event.getOrderType())
                .currency(event.getCurrency())
                .balance(event.getBalance())
                .comment(event.getComment())
                .createdAt(Instant.now())
                .build();
    }

    public OrderCardDto toDto(OrderCard order) {
        var dto = new OrderCardDto();
        dto.setTraceId(order.getTraceId());
        dto.setUserId(order.getUserId());
        dto.setCardId(order.getCardId());
        dto.setCardType(order.getCardType());
        dto.setOrderType(OrderType.CARD);
        dto.setCardReceivingMethod(order.getCardReceivingMethod());
        dto.setComment(order.getComment());
        dto.setCurrency(order.getCurrency());
        dto.setBalance(order.getBalance());
        dto.setCreatedAt(order.getRequestTimestamp());
        if (order.getOrderDelivery() != null){
            dto.setDeliveryRequest(toCardDeliveryRequest(order.getOrderDelivery()));
        }
        return dto;
    }

    private OrderDelivery toCardDelivery(CardDeliveryRequest delivery) {
        return OrderDelivery.builder()
                .plannedDeliveryTime(delivery.plannedDeliveryTime())
                .destinationAddress(addressMapper.toAddress(delivery.address()))
                .personType(PersonType.PHYSICAL)
                .build();
    }

    private CardDeliveryRequest toCardDeliveryRequest(OrderDelivery delivery) {
        return new CardDeliveryRequest(
                delivery.getPlannedDeliveryTime(),
                addressMapper.toAddressRequestFromEntity(delivery.getDestinationAddress())
        );
    }

    public OrderInvoiceResponse toResponse(OrderCard order) {
        return OrderInvoiceResponse.builder()
                .invoiceId(order.getInvoiceId())
                .createdAt(Instant.now())
                .build();
    }

    public BaseMessage toMessage(OrderCard order) {
        BaseMessage message = new BaseMessage();
        message.setTraceId(order.getTraceId());
        message.setUserId(order.getUserId());
        message.setOrderId(order.getId());
        message.setProductId(order.getCardId());
        message.setStatus(order.getStatus());
        message.setData(toResponse(order));
        message.setMessage(order.getComment());
        message.setTimestamp(order.getRequestTimestamp());
        return message;
    }
}
