package com.github.seecret1.cardservice.dto.order.message;

import com.github.seecret1.cardservice.entity.enums.CardAction;
import com.github.seecret1.cardservice.entity.enums.CardActionStatus;
import com.github.seecret1.cardservice.entity.enums.CardType;
import jakarta.validation.ValidationException;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class OrderUpdateCardDto extends OrderDto {

    private String cardId;

    private CardType cardType;

    private CardAction action;

    private String currency;

    private String invoiceId;

    private LocalDate dateExpiry;

    private CardActionStatus status;

    private String message;

    @Override
    public void validate() {
        if (userId == null || cardId == null || traceId == null) {
            throw new ValidationException("Ids must not be null");
        }
        if (userId.isBlank() || cardId.isBlank() || traceId.isBlank()) {
            throw new ValidationException("Ids must not be blank");
        }
        if (cardType == null || orderType != OrderType.CARD) {
            throw new ValidationException("Must not be null fields");
        }
        if (action == null) {
            throw new ValidationException("Action must not be null");
        }
        if (invoiceId == null || invoiceId.isBlank()) {
            throw new ValidationException("Invoice ID must be set");
        }
        if (action == CardAction.EXTENDING && dateExpiry == null) {
            throw new ValidationException("Target expiry date must be set for extension");
        }
    }
}
