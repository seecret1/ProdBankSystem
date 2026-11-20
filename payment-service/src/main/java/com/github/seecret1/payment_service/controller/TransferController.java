package com.github.seecret1.payment_service.controller;

import com.github.seecret1.jwt_common.security.UserPrincipal;
import com.github.seecret1.payment_service.dto.payment.PaymentResponse;
import com.github.seecret1.payment_service.dto.transfer.CardTransferRequest;
import com.github.seecret1.payment_service.dto.transfer.InvoiceTransferRequest;
import com.github.seecret1.payment_service.dto.transfer.PhoneTransferRequest;
import com.github.seecret1.payment_service.service.TransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/public/payments/transfers")
@PreAuthorize("hasAnyRole('ROLE_USER', 'ROLE_ADMIN', 'ROLE_MANAGER')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Transfer API", description = "Transfers resolved by invoice, card or phone")
public class TransferController {

    private final TransferService transferService;

    @PostMapping("/by-invoice")
    @Operation(summary = "Create transfer by invoice")
    public ResponseEntity<PaymentResponse> createByInvoice(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody InvoiceTransferRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(transferService.createByInvoice(principal.getUserId(), request));
    }

    @PostMapping("/by-card")
    @Operation(summary = "Create transfer by card number")
    public ResponseEntity<PaymentResponse> createByCard(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CardTransferRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(transferService.createByCard(principal.getUserId(), request));
    }

    @PostMapping("/by-phone")
    @Operation(summary = "Create transfer by phone number")
    public ResponseEntity<PaymentResponse> createByPhone(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody PhoneTransferRequest request
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(transferService.createByPhone(principal.getUserId(), request));
    }
}
