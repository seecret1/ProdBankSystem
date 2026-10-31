package com.github.seecret1.delivery_service.controller.privates;

import com.github.seecret1.delivery_service.aop.CourierOnly;
import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.delivery_service.service.DeliveryOrderWorkflowService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@CourierOnly
@RestController
@PreAuthorize("hasRole('ROLE_USER')")
@RequestMapping("/api/v1/private/deliveries")
@RequiredArgsConstructor
public class DeliveryOrderWorkflowController {

    private final DeliveryOrderWorkflowService deliveryOrderWorkflowService;

    @PostMapping("/{orderDeliveryId}/start-pickup")
    public ResponseEntity<DeliveryResponse> startPickup(
            @PathVariable String orderDeliveryId
    ) {
        return updateStatusOrders(orderDeliveryId, DeliveryStatus.PICKING_UP);
    }

    @PostMapping("/{orderDeliveryId}/confirm-pickup")
    public ResponseEntity<DeliveryResponse> confirmPickup(
            @PathVariable String orderDeliveryId
    ) {
        return updateStatusOrders(orderDeliveryId, DeliveryStatus.PICKED_UP);
    }

    @PostMapping("/{orderDeliveryId}/start-transit")
    public ResponseEntity<DeliveryResponse> startTransit(
            @PathVariable String orderDeliveryId
    ) {
        return updateStatusOrders(orderDeliveryId, DeliveryStatus.IN_TRANSIT);
    }

    @PostMapping("/{orderDeliveryId}/complete")
    public ResponseEntity<DeliveryResponse> complete(
            @PathVariable String orderDeliveryId
    ) {
        return updateStatusOrders(orderDeliveryId, DeliveryStatus.DELIVERED);
    }

    @PostMapping("/{orderDeliveryId}/fail")
    public ResponseEntity<DeliveryResponse> fail(
            @PathVariable String orderDeliveryId
    ) {
        return updateStatusOrders(orderDeliveryId, DeliveryStatus.FAILED);
    }

    @PostMapping("/{orderDeliveryId}/cancel")
    public ResponseEntity<DeliveryResponse> cancel(
            @PathVariable String orderDeliveryId
    ) {
        return updateStatusOrders(orderDeliveryId, DeliveryStatus.CANCELLED);
    }

    private ResponseEntity<DeliveryResponse> updateStatusOrders(
            String orderDeliveryId,
            DeliveryStatus status
    ) {
        DeliveryResponse response = deliveryOrderWorkflowService
                .updateStatusOrders(orderDeliveryId, status);
        return ResponseEntity.ok(response);
    }
}
