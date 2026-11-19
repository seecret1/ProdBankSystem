package com.github.seecret1.cardservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.cardservice.config.kafka.properties.KafkaProperties;
import com.github.seecret1.cardservice.dto.recipient.RecipientCardEvent;
import com.github.seecret1.cardservice.entity.Card;
import com.github.seecret1.cardservice.entity.RecipientEventOutbox;
import com.github.seecret1.cardservice.entity.enums.CardStatus;
import com.github.seecret1.cardservice.repository.RecipientEventOutboxRepository;
import com.github.seecret1.cardservice.service.impl.RecipientCardEventServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RecipientCardEventServiceImplTest {

    private static final String SECRET = "test-recipient-card-hmac-secret-1234567890";

    @Test
    void enqueuesActiveExtendedCard() throws Exception {
        var repository = mock(RecipientEventOutboxRepository.class);
        when(repository.nextEventVersion()).thenReturn(7L);
        var kafkaProperties = new KafkaProperties();
        kafkaProperties.setRecipientCardsTopic("recipient-cards");
        var objectMapper = new ObjectMapper().findAndRegisterModules();
        var service = new RecipientCardEventServiceImpl(
                repository, objectMapper, kafkaProperties, SECRET);
        var card = Card.builder()
                .id("card")
                .number("2200000000000004")
                .invoiceId("invoice")
                .status(CardStatus.EXTENDED)
                .dateExpiry(LocalDate.now().plusYears(1))
                .deleted(false)
                .build();

        service.enqueue(card);

        var captor = ArgumentCaptor.forClass(RecipientEventOutbox.class);
        verify(repository).save(captor.capture());
        var outbox = captor.getValue();
        var event = objectMapper.readValue(outbox.getPayload(), RecipientCardEvent.class);
        assertThat(outbox.getTopic()).isEqualTo("recipient-cards");
        assertThat(outbox.getAggregateKey()).isEqualTo("card");
        assertThat(event.active()).isTrue();
        assertThat(event.invoiceId()).isEqualTo("invoice");
        assertThat(event.version()).isEqualTo(7);
    }
}
