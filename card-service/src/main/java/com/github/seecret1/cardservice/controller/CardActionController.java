package com.github.seecret1.cardservice.controller;

import com.github.seecret1.cardservice.dto.order.message.OrderUpdateCardDto;
import com.github.seecret1.cardservice.entity.enums.CardAction;
import com.github.seecret1.cardservice.service.CardActionService;
import com.github.seecret1.jwt_common.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/public/cards")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ROLE_USER', 'ROLE_ADMIN', 'ROLE_MANAGER')")
public class CardActionController {
    private final CardActionService actions;
    private final com.github.seecret1.cardservice.kafka.CardActionMessaging messaging;

    @PatchMapping("/{id}/extend")
    public ResponseEntity<OrderUpdateCardDto> extend(
            @PathVariable String id,
            @RequestHeader(value = "Idempotency-Key", required = false) String requestId,
            @AuthenticationPrincipal UserPrincipal principal,
            Authentication authentication
    ) {
        return ResponseEntity
                .accepted()
                .body(messaging.request(id, CardAction.EXTENDING, principal.getUserId(),
                        isAdmin(authentication), requestId));
    }

    @PostMapping("/{id}/actions")
    public ResponseEntity<OrderUpdateCardDto> request(
            @PathVariable String id,
            @RequestParam CardAction action,
            @RequestHeader(value = "Idempotency-Key", required = false) String requestId,
            @AuthenticationPrincipal UserPrincipal principal,
            Authentication authentication
    ) {
        return ResponseEntity
                .accepted()
                .body(messaging.request(id, action, principal.getUserId(), isAdmin(authentication), requestId));
    }

    @GetMapping("/actions/{id}")
    public OrderUpdateCardDto get(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal,
            Authentication authentication
    ) {
        return actions.get(id, principal.getUserId(), isAdmin(authentication));
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}
