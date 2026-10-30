package com.github.seecret1.delivery_service.controller;

import com.github.seecret1.delivery_service.aop.CourierOnly;
import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.delivery_service.service.DeliveryOrderWorkflowService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/private/deliveries")
@RequiredArgsConstructor
public class DeliveryOrderWorkflowController {

    private final DeliveryOrderWorkflowService deliveryOrderWorkflowService;

    @CourierOnly
    @PatchMapping("/{orderDeliveryId}/status")
    @PreAuthorize("hasRole('ROLE_USER')")
    public ResponseEntity<DeliveryResponse> updateStatusOrders(
            @PathVariable String orderDeliveryId,
            @RequestParam DeliveryStatus status
    ) {
        return ResponseEntity.ok(
                deliveryOrderWorkflowService.updateStatusOrders(orderDeliveryId, status)
        );
    }
}
