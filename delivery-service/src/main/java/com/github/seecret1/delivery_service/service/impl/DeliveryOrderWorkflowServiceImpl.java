package com.github.seecret1.delivery_service.service.impl;

import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.delivery_service.exception.DeliveryStatusException;
import com.github.seecret1.delivery_service.mapper.DeliveryMapper;
import com.github.seecret1.delivery_service.repository.DeliveryRepository;
import com.github.seecret1.delivery_service.service.DeliveryOrderWorkflowService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryOrderWorkflowServiceImpl implements DeliveryOrderWorkflowService {

    private final DeliveryRepository deliveryRepository;

    private final DeliveryMapper deliveryMapper;

    @Override
    @Transactional
    public DeliveryResponse updateStatusOrders(String orderDeliveryId, DeliveryStatus status) {
        log.info("Update status orders for orderDeliveryId={} to status={}", orderDeliveryId, status);
        var orderDelivery = deliveryRepository.findById(orderDeliveryId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Order not found by ID: " + orderDeliveryId
                ));
        checkStatus(orderDeliveryId, status);
        orderDelivery.setStatus(status);
        deliveryRepository.save(orderDelivery);
        return deliveryMapper.toResponse(orderDelivery);
    }

    private void checkStatus(String orderDeliveryId, DeliveryStatus status) {
        switch (status) {
            case PICKING_UP, PICKED_UP, IN_TRANSIT, DELIVERED, CANCELLED -> {
                log.info("Courier updated order={}, status={}", orderDeliveryId, status);
                //TODO: добавить отправку уведомлений
            }
            default -> throw new DeliveryStatusException("Invalid status: " + status);
        }
    }
}
