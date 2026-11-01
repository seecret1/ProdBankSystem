package com.github.seecret1.delivery_service.controller.publics;

import com.github.seecret1.delivery_service.aop.DeliveryOwnerOnly;
import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.service.DeliveryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/private/deliveries")
@RequiredArgsConstructor
public class DeliveryPublicController {

    private final DeliveryService deliveryService;

    @GetMapping("/orders/{orderId}/tracking")
    @PreAuthorize("hasRole('ROLE_USER')")
    @DeliveryOwnerOnly
    public ResponseEntity<DeliveryResponse> track(
            @PathVariable String orderId
    ) {
        return ResponseEntity.ok(deliveryService.track(orderId));
    }
}
