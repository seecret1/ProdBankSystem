package com.github.seecret1.cardservice.controller;

import com.github.seecret1.cardservice.dto.recipient.CardRecipientRequest;
import com.github.seecret1.cardservice.dto.recipient.CardRecipientResponse;
import com.github.seecret1.cardservice.service.CardRecipientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/internal/cards/recipients")
public class CardRecipientInternalController {

    private final CardRecipientService cardRecipientService;

    @PostMapping("/resolve")
    public CardRecipientResponse resolve(
            @Valid @RequestBody CardRecipientRequest request
    ) {
        return cardRecipientService.resolve(request.cardNumber());
    }
}
