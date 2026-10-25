package com.github.seecret1.invoice_service.entity;

import com.github.seecret1.invoice_service.entity.enums.CardAction;
import com.github.seecret1.invoice_service.entity.enums.CardActionStatus;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Getter
@Setter
@Builder
@Entity
@Table(name = "invoice_card_actions", schema = "invoice_bank")
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceCardAction {

    @Id
    private String id;

    private String invoiceId;

    private String cardId;

    private String userId;

    @Enumerated(EnumType.STRING)
    private CardAction action;

    private LocalDate dateExpiry;

    @Enumerated(EnumType.STRING)
    private CardActionStatus status;

    private String message;
}
