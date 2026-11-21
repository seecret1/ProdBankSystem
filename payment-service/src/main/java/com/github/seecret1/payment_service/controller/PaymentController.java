package com.github.seecret1.payment_service.controller;

import com.github.seecret1.jwt_common.security.UserPrincipal;
import com.github.seecret1.payment_service.aop.SecurePaymentCreation;
import com.github.seecret1.payment_service.dto.payment.PaymentRequest;
import com.github.seecret1.payment_service.dto.payment.PaymentResponse;
import com.github.seecret1.payment_service.dto.security.*;
import com.github.seecret1.payment_service.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequestMapping("/api/v1/public/payments")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ROLE_USER', 'ROLE_ADMIN', 'ROLE_MANAGER')")
@Tag(name = "Payment API", description = "API for create payment")
public class PaymentController {

    private final PaymentService orderPaymentService;

    @PostMapping
    @SecurePaymentCreation
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Create payment")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Created payment"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden")
    })
    public ResponseEntity<PaymentResponse> createPayment(
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            @Valid @RequestBody PaymentRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(orderPaymentService.create(
                        userPrincipal.getUserId(),
                        request
                ));
    }

    @GetMapping("/{paymentId}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Get current payment status")
    public PaymentResponse getPayment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String paymentId
    ) {
        return orderPaymentService.getById(principal.getUserId(), paymentId);
    }

    @PostMapping("/{paymentId}/confirm")
    public PaymentResponse confirmPayment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String paymentId,
            @Valid @RequestBody ConfirmPaymentRequest request
    ) {
        return orderPaymentService.confirm(principal.getUserId(), paymentId, request.confirmationToken());
    }
}
