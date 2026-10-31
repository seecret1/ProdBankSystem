package com.github.seecret1.delivery_service.service.impl;

import com.github.seecret1.delivery_service.dto.BaseMessage;
import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.dto.address.AddressPair;
import com.github.seecret1.delivery_service.dto.order.OrderCardDeliveryDto;
import com.github.seecret1.delivery_service.entity.CardDelivery;
import com.github.seecret1.delivery_service.entity.Courier;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.delivery_service.entity.enums.OrderStatus;
import com.github.seecret1.delivery_service.exception.DeliveryException;
import com.github.seecret1.delivery_service.exception.NotActiveCouriers;
import com.github.seecret1.delivery_service.mapper.DeliveryMapper;
import com.github.seecret1.delivery_service.repository.DeliveryRepository;
import com.github.seecret1.delivery_service.service.CourierService;
import com.github.seecret1.delivery_service.service.DeliveryService;
import com.github.seecret1.delivery_service.service.processed.AddressProcessed;
import com.github.seecret1.delivery_service.service.processed.RecipientProcessed;
import com.github.seecret1.delivery_service.utils.PhoneUtils;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryServiceImpl implements DeliveryService {

    private final RecipientProcessed recipientProcessed;

    private final DeliveryRepository deliveryRepository;

    private final DeliveryMapper deliveryMapper;

    private final AddressProcessed addressProcessed;

    private final CourierService courierService;

    @Override
    @Transactional
    public BaseMessage create(OrderCardDeliveryDto event) {
        try {
            event.validate();
            checkPhone(event.getContactPhone());

            var existing = deliveryRepository.findByTraceId(event.getTraceId());
            if (existing.isPresent()) {
                var delivery = existing.get();
                if (!Objects.equals(delivery.getOrderId(), event.getOrderId())
                        || !Objects.equals(delivery.getRecipient().getUserId(), event.getUserId())) {
                    throw new DeliveryException("Trace ID belongs to another delivery request");
                }
                return result(delivery, event.getTraceId());
            }

            var recipient = recipientProcessed.processDelivery(event);

            AddressPair addressPair = addressProcessed.processOriginalAndDestinationAddresses(
                    event.getOriginAddress(), event.getDestinationAddress()
            );
            var delivery = deliveryMapper.toEntity(
                    event,
                    recipient,
                    addressPair.origin(),
                    addressPair.destination()
            );

            assignCourier(delivery);

            deliveryRepository.save(delivery);
            log.debug("Delivery prepared for commit: orderId={}", event.getOrderId());
            return result(delivery, event.getTraceId());
        } catch (Exception e) {
            log.error("Error create delivery: {}", e.getMessage());
            throw e;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryResponse track(String orderId) {
        CardDelivery delivery = deliveryRepository.findFirstByOrderIdAndDeletedFalse(orderId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Delivery for order %s not found".formatted(orderId)
                ));
        return deliveryMapper.toResponse(delivery);
    }

    private void assignCourier(CardDelivery delivery) {
        try {
            Courier courier = courierService.assignFirstAvailable();
            delivery.assignCourier(courier);
            log.info("Assigned courier {} to delivery {}", courier.getId(), delivery.getId());
        } catch (NotActiveCouriers ex) {
            delivery.setStatus(DeliveryStatus.NOT_COURIER);
        }
    }

    private BaseMessage result(CardDelivery delivery, String traceId) {
        var message = deliveryMapper.toMessage(delivery, traceId);
        boolean assigned = delivery.getStatus() == DeliveryStatus.ASSIGNED;
        message.setStatus(assigned ? OrderStatus.SUCCESS : OrderStatus.REJECTED);
        message.setMessage(assigned ? "Courier assigned" : new NotActiveCouriers().getMessage());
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
