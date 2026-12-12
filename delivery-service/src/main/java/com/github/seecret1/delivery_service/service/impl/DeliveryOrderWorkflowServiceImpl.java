package com.github.seecret1.delivery_service.service.impl;

import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.entity.CardDelivery;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.delivery_service.exception.DeliveryStatusException;
import com.github.seecret1.delivery_service.mapper.DeliveryMapper;
import com.github.seecret1.delivery_service.repository.DeliveryRepository;
import com.github.seecret1.delivery_service.service.CourierService;
import com.github.seecret1.delivery_service.service.DeliveryNotificationService;
import com.github.seecret1.delivery_service.service.DeliveryOrderWorkflowService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryOrderWorkflowServiceImpl implements DeliveryOrderWorkflowService {

    private final DeliveryRepository deliveryRepository;

    private final DeliveryMapper deliveryMapper;

    private final CourierService courierService;

    private final Clock clock;

    private final DeliveryNotificationService deliveryNotificationService;

    @Override
    @Transactional
    @CacheEvict(value = {
            "deliveryTracking", "deliveryAdminList", "deliveryById", "deliveryByUser", "courierAll", "courierById"
    }, allEntries = true)
    public DeliveryResponse updateStatusOrders(String orderDeliveryId, DeliveryStatus status) {
        log.info("Update status orders for orderDeliveryId={} to status={}", orderDeliveryId, status);

        var orderDelivery = deliveryRepository.findById(orderDeliveryId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Order not found by ID: " + orderDeliveryId
                ));

        updateStatus(orderDelivery, status);
        deliveryRepository.save(orderDelivery);
        deliveryNotificationService.sendStatusNotification(orderDelivery);
        return deliveryMapper.toResponse(orderDelivery);
    }

    private void updateStatus(CardDelivery orderDelivery, DeliveryStatus status) {
        validateTransition(orderDelivery.getStatus(), status);
        orderDelivery.setStatus(status);

        switch (status) {
            case PICKED_UP -> orderDelivery.setPickupDate(clock.instant());
            case DELIVERED -> {
                Instant deliveredAt = clock.instant();
                orderDelivery.setDeliveredAt(deliveredAt);
                if (orderDelivery.getPickupDate() != null) {
                    orderDelivery.setDeliveryDuration(
                            Duration.between(orderDelivery.getPickupDate(), deliveredAt).toString()
                    );
                }
                courierService.setBusy(orderDelivery.getCourier());
            }
            case FAILED, CANCELLED -> releaseCourier(orderDelivery);
            case PICKING_UP, IN_TRANSIT -> {
                //TODO: добавить логику если потребуется
            }
            default -> throw new DeliveryStatusException("Invalid status: " + status);
        }

        log.info("Courier updated order={}, status={}", orderDelivery.getId(), status);
    }

    private void validateTransition(DeliveryStatus currentStatus, DeliveryStatus targetStatus) {
        boolean allowed = switch (targetStatus) {
            case PICKING_UP -> currentStatus == DeliveryStatus.ASSIGNED;
            case PICKED_UP -> currentStatus == DeliveryStatus.PICKING_UP;
            case IN_TRANSIT -> currentStatus == DeliveryStatus.PICKED_UP;
            case DELIVERED -> currentStatus == DeliveryStatus.IN_TRANSIT;
            case FAILED, CANCELLED -> isActive(currentStatus);
            default -> throw new DeliveryStatusException("Invalid status: " + targetStatus);
        };

        if (!allowed) {
            throw new DeliveryStatusException(
                    "Cannot change delivery status from %s to %s"
                            .formatted(currentStatus, targetStatus)
            );
        }
    }

    private boolean isActive(DeliveryStatus status) {
        return switch (status) {
            case ASSIGNED, PICKING_UP, PICKED_UP, IN_TRANSIT -> true;
            default -> false;
        };
    }

    private void releaseCourier(CardDelivery orderDelivery) {
        if (orderDelivery.getCourier() != null) {
            courierService.release(orderDelivery.getCourier());
        }
    }
}
