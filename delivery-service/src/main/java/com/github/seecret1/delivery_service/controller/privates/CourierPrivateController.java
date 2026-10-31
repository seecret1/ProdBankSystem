package com.github.seecret1.delivery_service.controller.privates;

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
public class CourierPrivateController {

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

    @GetMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_MANAGER')")
    public ResponseEntity<List<CourierDto>> findAll() {
        return ResponseEntity.ok(courierService.findAll());
    }

    @GetMapping("/{courierId}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_MANAGER')")
    public ResponseEntity<CourierDto> findById(@PathVariable String courierId) {
        return ResponseEntity.ok(courierService.findById(courierId));
    }

    @PutMapping("/{courierId}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ResponseEntity<CourierDto> update(
            @PathVariable String courierId,
            @Valid @RequestBody CourierDto dto
    ) {
        return ResponseEntity.ok(courierService.update(courierId, dto));
    }

    @PatchMapping("/{courierId}/availability")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_MANAGER')")
    public ResponseEntity<CourierDto> setAvailability(
            @PathVariable String courierId,
            @RequestParam boolean busy
    ) {
        return ResponseEntity.ok(courierService.setBusy(courierId, busy));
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
