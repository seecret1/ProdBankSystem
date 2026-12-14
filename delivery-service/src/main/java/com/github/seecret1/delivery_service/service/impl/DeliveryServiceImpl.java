package com.github.seecret1.delivery_service.service.impl;

import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.dto.address.AddressPair;
import com.github.seecret1.delivery_service.dto.order.OrderCardDeliveryDto;
import com.github.seecret1.delivery_service.entity.CardDelivery;
import com.github.seecret1.delivery_service.entity.Courier;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.delivery_service.exception.DeliveryException;
import com.github.seecret1.delivery_service.exception.NotActiveCouriers;
import com.github.seecret1.delivery_service.mapper.DeliveryMapper;
import com.github.seecret1.delivery_service.repository.DeliveryRepository;
import com.github.seecret1.delivery_service.service.CourierService;
import com.github.seecret1.delivery_service.service.DeliveryNotificationService;
import com.github.seecret1.delivery_service.service.DeliveryService;
import com.github.seecret1.delivery_service.service.processed.AddressProcessed;
import com.github.seecret1.delivery_service.service.processed.RecipientProcessed;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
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

    private final DeliveryNotificationService deliveryNotificationService;

    @Override
    @Transactional
    @CacheEvict(value = {
            "deliveryTracking", "deliveryAdminList", "deliveryById", "deliveryByUser", "courierAll", "courierById"
    }, allEntries = true)
    public DeliveryResponse create(OrderCardDeliveryDto event) {
        var existing = deliveryRepository.findByTraceId(event.getTraceId());
        if (existing.isPresent()) {
            var delivery = existing.get();
            if (!Objects.equals(delivery.getOrderId(), event.getOrderId())
                    || !Objects.equals(delivery.getRecipient().getUserId(), event.getUserId())) {
                throw new DeliveryException("Trace ID belongs to another delivery request");
            }
            return deliveryMapper.toResponse(delivery);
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
        deliveryNotificationService.sendStatusNotification(delivery);
        log.debug("Delivery prepared for commit: orderId={}", event.getOrderId());
        return deliveryMapper.toResponse(delivery);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "deliveryTracking", key = "#orderId")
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
}
