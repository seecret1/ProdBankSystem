package com.github.seecret1.delivery_service.kafka;

import com.github.seecret1.delivery_service.dto.BaseMessage;
import com.github.seecret1.delivery_service.entity.enums.OrderStatus;
import com.github.seecret1.delivery_service.kafka.consumer.DeliveryOrderConsumer;
import com.github.seecret1.delivery_service.kafka.consumer.DeliveryRetryConsumer;
import com.github.seecret1.delivery_service.kafka.producer.DeliveryKafkaProducerService;
import com.github.seecret1.delivery_service.service.processed.DeliveryProcessed;
import com.github.seecret1.delivery_service.utils.DeliveryTestDataFactory;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

class DeliveryResultPublicationTest {
    @Test
    void bothConsumersPublishRejectionAfterServiceReturns() {
        var processed = mock(DeliveryProcessed.class);
        var producer = mock(DeliveryKafkaProducerService.class);
        var dto = DeliveryTestDataFactory.validOrderCardDeliveryDto();
        var reply = BaseMessage.builder().status(OrderStatus.REJECTED).build();
        when(processed.process(dto)).thenReturn(reply);
        var record = new ConsumerRecord<>("delivery", 0, 1L, "trace", dto);
        new DeliveryOrderConsumer(processed, producer).listenDeliveryOrder(record);
        new DeliveryRetryConsumer(processed, producer).listenRetry(record);
        var sequence = inOrder(processed, producer);
        sequence.verify(processed).process(dto);
        sequence.verify(producer).sendWithWait(reply);
        sequence.verify(processed).process(dto);
        sequence.verify(producer).sendWithWait(reply);
    }

    @Test
    void failedReplyPublicationPropagatesForKafkaRetry() {
        var processed = mock(DeliveryProcessed.class);
        var producer = mock(DeliveryKafkaProducerService.class);
        var dto = DeliveryTestDataFactory.validOrderCardDeliveryDto();
        var reply = new BaseMessage();
        when(processed.process(dto)).thenReturn(reply);
        doThrow(new IllegalStateException("Kafka unavailable")).when(producer).sendWithWait(reply);
        assertThatThrownBy(() -> new DeliveryOrderConsumer(processed, producer)
                .listenDeliveryOrder(new ConsumerRecord<>("delivery", 0, 1L, "trace", dto)))
                .isInstanceOf(IllegalStateException.class);
    }
}
