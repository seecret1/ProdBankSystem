package com.github.seecret1.delivery_service.mapper;

import com.github.seecret1.delivery_service.dto.BaseMessage;
import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.dto.order.OrderCardDeliveryDto;
import com.github.seecret1.delivery_service.entity.Address;
import com.github.seecret1.delivery_service.entity.CardDelivery;
import com.github.seecret1.delivery_service.entity.Recipient;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import static org.mapstruct.InjectionStrategy.CONSTRUCTOR;
import static org.mapstruct.MappingConstants.ComponentModel.SPRING;

@Mapper(
        componentModel = SPRING,
        injectionStrategy = CONSTRUCTOR,
        uses = {AddressMapper.class, RecipientMapper.class}
)
public interface DeliveryMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "traceId", source = "dto.traceId")
    @Mapping(target = "orderId", source = "dto.orderId")
    @Mapping(target = "recipient", source = "recipient")
    @Mapping(target = "originAddress", source = "originalAddress")
    @Mapping(target = "destinationAddress", source = "destinationAddress")
    @Mapping(target = "plannedDeliveryTime", source = "dto.plannedDeliveryTime")
    @Mapping(target = "cardType", source = "dto.cardType")
    @Mapping(target = "status", constant = "CREATED")
    @Mapping(target = "deleted", constant = "false")
    @Mapping(target = "courier", ignore = true)
    @Mapping(target = "deliveryDuration", ignore = true)
    @Mapping(target = "pickupDate", ignore = true)
    @Mapping(target = "deliveredAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    @Mapping(target = "deletedBy", ignore = true)
    CardDelivery toEntity(OrderCardDeliveryDto dto, Recipient recipient, Address originalAddress, Address destinationAddress);

    @Mapping(target = "deliveryId", source = "id")
    @Mapping(target = "courierId", source = "courier.id")
    @Mapping(target = "courierContactPhone", source = "courier.contactPhone")
    @Mapping(target = "originAddress", source = "originAddress", qualifiedByName = "fromAddress")
    @Mapping(target = "destinationAddress", source = "destinationAddress", qualifiedByName = "fromAddress")
    DeliveryResponse toResponse(CardDelivery cardDelivery);

    @Mapping(target = "traceId", source = "traceId")
    @Mapping(target = "orderId", source = "cardDelivery.orderId")
    @Mapping(target = "userId", source = "cardDelivery.recipient.userId")
    @Mapping(target = "productId", source = "cardDelivery.id")
    @Mapping(target = "status", constant = "PENDING")
    @Mapping(target = "data", expression = "java(toResponse(cardDelivery))")
    @Mapping(target = "message", constant = "Delivery request accepted")
    @Mapping(target = "timestamp", expression = "java(java.time.Instant.now())")
    BaseMessage toMessage(CardDelivery cardDelivery, String traceId);
}
