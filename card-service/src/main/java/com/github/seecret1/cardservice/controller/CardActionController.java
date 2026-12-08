package com.github.seecret1.cardservice.controller;

import com.github.seecret1.cardservice.aop.AccessMode;
import com.github.seecret1.cardservice.aop.CardAccess;
import com.github.seecret1.cardservice.aop.CardResource;
import com.github.seecret1.cardservice.dto.order.message.OrderUpdateCardDto;
import com.github.seecret1.cardservice.entity.enums.CardAction;
import com.github.seecret1.cardservice.service.processing.CardActionProcessing;
import com.github.seecret1.cardservice.service.impl.CardActionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/public/cards")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ROLE_USER', 'ROLE_ADMIN', 'ROLE_MANAGER')")
public class CardActionController {

    private final CardActionService actions;

    private final CardActionProcessing messaging;

    @PatchMapping("/{id}/extend")
    @CardAccess(resource = CardResource.CARD_ID, mode = AccessMode.WRITE)
    public ResponseEntity<OrderUpdateCardDto> extend(
            @PathVariable String id,
            @RequestHeader(value = "Idempotency-Key", required = false) String requestId
    ) {
        return ResponseEntity
                .accepted()
                .body(messaging.request(id, CardAction.EXTENDING, requestId));
    }

    @PostMapping("/{id}/actions")
    @CardAccess(resource = CardResource.CARD_ID, mode = AccessMode.WRITE)
    public ResponseEntity<OrderUpdateCardDto> request(
            @PathVariable String id,
            @RequestParam CardAction action,
            @RequestHeader(value = "Idempotency-Key", required = false) String requestId
    ) {
        return ResponseEntity
                .accepted()
                .body(messaging.request(id, action, requestId));
    }

    @GetMapping("/actions/{id}")
    @CardAccess(resource = CardResource.ACTION_ID, mode = AccessMode.READ)
    public OrderUpdateCardDto get(
            @PathVariable String id
    ) {
        return actions.findById(id);
    }
}
