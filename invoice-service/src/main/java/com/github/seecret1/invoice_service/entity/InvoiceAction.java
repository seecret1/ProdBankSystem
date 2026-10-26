package com.github.seecret1.invoice_service.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Getter
@Setter
@Builder
@Entity
@Table(name = "invoice_actions", schema = "invoice_bank")
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceAction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    private String invoiceId;

    private String userId;

    private String action;

    private String previousStatus;

    private Instant createdAt;
}
