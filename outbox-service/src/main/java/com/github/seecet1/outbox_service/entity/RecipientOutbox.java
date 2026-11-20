package com.github.seecet1.outbox_service.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class RecipientOutbox extends BaseOutboxEntity {

    private String aggregateKey;

    private Long eventVersion;

    private String topic;
}
