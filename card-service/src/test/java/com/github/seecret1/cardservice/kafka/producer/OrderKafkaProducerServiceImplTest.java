package com.github.seecret1.cardservice.kafka.producer;

import com.github.seecret1.cardservice.config.kafka.properties.KafkaProperties;
import com.github.seecret1.cardservice.dto.order.CardReceivingMethod;
import com.github.seecret1.cardservice.dto.order.message.OrderCardDto;
import com.github.seecret1.cardservice.dto.order.message.OrderDto;
import com.github.seecret1.cardservice.entity.enums.CardType;
import jakarta.validation.ValidationException;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.retry.support.RetryTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderKafkaProducerServiceImplTest {

    @Mock
    private KafkaTemplate<String, OrderCardDto> kafkaTemplate;

    private OrderKafkaProducerServiceImpl producer;

    @BeforeEach
    void setUp() {
        KafkaProperties properties = new KafkaProperties();
        properties.setOrderRequestsTopic("orders-debit");
        properties.setTimeoutSeconds(1);
        producer = new OrderKafkaProducerServiceImpl(properties, new RetryTemplate(), kafkaTemplate);
    }

    @Test
    void shouldSendCreationRequestToDebitOrdersTopic() {
        OrderCardDto request = validRequest();
        when(kafkaTemplate.send(any(ProducerRecord.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        producer.sendWithWait(request);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<ProducerRecord<String, OrderCardDto>> captor =
                ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(captor.capture());
        assertThat(captor.getValue().topic()).isEqualTo("orders-debit");
        assertThat(captor.getValue().key()).isEqualTo(request.getTraceId());
        assertThat(captor.getValue().value()).isSameAs(request);
    }

    @Test
    void shouldRejectInvalidRequestBeforeKafkaSend() {
        OrderCardDto request = validRequest();
        request.setCurrency(null);

        assertThatThrownBy(() -> producer.sendWithWait(request))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Currency");
        verify(kafkaTemplate, never()).send(any(ProducerRecord.class));
    }

    private OrderCardDto validRequest() {
        OrderCardDto request = new OrderCardDto();
        request.setTraceId("trace-id");
        request.setUserId("user-id");
        request.setOrderType(OrderDto.OrderType.CARD);
        request.setCreatedAt(Instant.now());
        request.setCardId("card-id");
        request.setCardType(CardType.DEBIT);
        request.setCardReceivingMethod(CardReceivingMethod.DIGITAL);
        request.setCurrency("RUB");
        request.setBalance(BigDecimal.ZERO);
        return request;
    }
}
