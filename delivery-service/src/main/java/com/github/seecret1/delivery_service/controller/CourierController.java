package com.github.seecret1.delivery_service.controller;

import com.github.seecret1.delivery_service.dto.CourierDto;
import com.github.seecret1.delivery_service.service.CourierService;
import com.github.seecret1.jwt_common.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/v1/private/couriers")
@RequiredArgsConstructor
public class CourierController {

    private final CourierService courierService;

    @PostMapping
    @PreAuthorize("hasRole('ROLE_ADMIN')") //TODO: добавить роль руководителя
    public ResponseEntity<CourierDto> create(
            @Valid @RequestBody CourierDto dto
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(courierService.create(dto));
    }

    @PatchMapping("/busy/{id}")
    @PreAuthorize("hasRole('ROLE_USER')")
    public ResponseEntity<CourierDto> closeBusy(
            @PathVariable String id
    ) {
        return ResponseEntity.ok(courierService.setBusy(id, false));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_MANAGER')")
    public ResponseEntity<List<CourierDto>> findAll() {
        return ResponseEntity.ok(courierService.findAll());
    }

    @GetMapping("/available")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_MANAGER')")
    public ResponseEntity<CourierDto> findAvailable() {
        return ResponseEntity.ok(courierService.findAvailable());
    }

    @DeleteMapping("/{courierId}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ResponseEntity<Void> delete(
            @PathVariable String courierId,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        courierService.delete(courierId, userPrincipal.getUsername());
        return ResponseEntity.noContent().build();
    }
}