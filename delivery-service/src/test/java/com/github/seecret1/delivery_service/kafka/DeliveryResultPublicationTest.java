package com.github.seecret1.delivery_service.kafka;

import com.github.seecret1.delivery_service.dto.BaseMessage;
import com.github.seecret1.delivery_service.entity.enums.OrderStatus;
import com.github.seecret1.delivery_service.kafka.consumer.DeliveryOrderConsumer;
import com.github.seecret1.delivery_service.kafka.consumer.DeliveryRetryConsumer;
import com.github.seecret1.delivery_service.kafka.producer.DeliveryKafkaProducerService;
import com.github.seecret1.delivery_service.service.DeliveryService;
import com.github.seecret1.delivery_service.utils.DeliveryTestDataFactory;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

class DeliveryResultPublicationTest {
    @Test
    void bothConsumersPublishRejectionAfterServiceReturns() {
        var service = mock(DeliveryService.class);
        var producer = mock(DeliveryKafkaProducerService.class);
        var dto = DeliveryTestDataFactory.validOrderCardDeliveryDto();
        var reply = BaseMessage.builder().status(OrderStatus.REJECTED).build();
        when(service.create(dto)).thenReturn(reply);
        var record = new ConsumerRecord<>("delivery", 0, 1L, "trace", dto);
        new DeliveryOrderConsumer(service, producer).listenDeliveryOrder(record);
        new DeliveryRetryConsumer(service, producer).listenRetry(record);
        var sequence = inOrder(service, producer);
        sequence.verify(service).create(dto);
        sequence.verify(producer).sendWithWait(reply);
        sequence.verify(service).create(dto);
        sequence.verify(producer).sendWithWait(reply);
    }

    @Test
    void failedReplyPublicationPropagatesForKafkaRetry() {
        var service = mock(DeliveryService.class);
        var producer = mock(DeliveryKafkaProducerService.class);
        var dto = DeliveryTestDataFactory.validOrderCardDeliveryDto();
        var reply = new BaseMessage();
        when(service.create(dto)).thenReturn(reply);
        doThrow(new IllegalStateException("Kafka unavailable")).when(producer).sendWithWait(reply);
        assertThatThrownBy(() -> new DeliveryOrderConsumer(service, producer)
                .listenDeliveryOrder(new ConsumerRecord<>("delivery", 0, 1L, "trace", dto)))
                .isInstanceOf(IllegalStateException.class);
    }
}
