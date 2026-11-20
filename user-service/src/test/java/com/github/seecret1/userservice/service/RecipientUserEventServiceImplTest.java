package com.github.seecret1.userservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.userservice.config.kafka.properties.KafkaProperties;
import com.github.seecret1.userservice.entity.User;
import com.github.seecret1.userservice.exception.PhoneNumberUnavailableException;
import com.github.seecret1.userservice.repository.RecipientEventOutboxRepository;
import com.github.seecret1.userservice.service.impl.RecipientUserEventServiceImpl;
import com.github.seecret1.userservice.utils.EncryptionUtils;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class RecipientUserEventServiceImplTest {

    @Test
    void rejectsUnreadablePhoneBeforeWritingOutbox() {
        var repository = mock(RecipientEventOutboxRepository.class);
        var encryption = mock(EncryptionUtils.class);
        when(encryption.decrypt("broken-ciphertext"))
                .thenThrow(new RuntimeException("decrypt failed"));
        var kafkaProperties = new KafkaProperties();
        kafkaProperties.setRecipientUsersTopic("recipient-users");
        var service = new RecipientUserEventServiceImpl(
                repository,
                encryption,
                new ObjectMapper(),
                "test-recipient-phone-hmac-secret-123456789",
                kafkaProperties
        );

        assertThatThrownBy(() -> service.enqueue(mock(User.class), "broken-ciphertext"))
                .isInstanceOf(PhoneNumberUnavailableException.class)
                .hasMessage("Phone number is missing or cannot be read");

        verifyNoInteractions(repository);
    }
}
