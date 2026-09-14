package com.github.seecet1.outbox_service.entity;

import com.github.seecet1.outbox_service.entity.enums.PaymentStatus;
import com.github.seecet1.outbox_service.entity.enums.PaymentType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class PaymentOutbox extends BaseOutboxEntity {

    private PaymentStatus status;

    private PaymentType eventType;
}
