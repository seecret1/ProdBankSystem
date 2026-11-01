package com.github.seecret1.delivery_service.controller.privates;

import com.github.seecret1.common.dto.PageResponse;
import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.model.DeliveryAdminFilter;
import com.github.seecret1.delivery_service.service.DeliveryAdminService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/private/deliveries/admin")
@PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_MANAGER')")
@RequiredArgsConstructor
public class DeliveryPrivateController {

    private final DeliveryAdminService deliveryAdminService;

    @GetMapping
    public ResponseEntity<PageResponse<DeliveryResponse>> findAll(
            @Valid DeliveryAdminFilter filter
    ) {
        return ResponseEntity.ok(deliveryAdminService.findAll(filter));
    }

    @GetMapping("/{deliveryId}")
    public ResponseEntity<DeliveryResponse> findById(
            @PathVariable @NotBlank String deliveryId
    ) {
        return ResponseEntity.ok(deliveryAdminService.findById(deliveryId));
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<DeliveryResponse> findByUserId(
            @PathVariable @NotBlank String userId
    ) {
        return ResponseEntity.ok(deliveryAdminService.findByUserId(userId));
    }
}
