package com.github.seecret1.delivery_service.service.processed;

import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.delivery_service.entity.enums.OrderStatus;
import com.github.seecret1.delivery_service.exception.ActiveDeliveryExistsException;
import com.github.seecret1.delivery_service.service.DeliveryService;
import com.github.seecret1.delivery_service.service.processed.impl.DeliveryProcessedImpl;
import com.github.seecret1.delivery_service.utils.DeliveryTestDataFactory;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DeliveryProcessedImplTest {

    private final DeliveryService deliveryService = mock(DeliveryService.class);
    private final DeliveryProcessedImpl processed = new DeliveryProcessedImpl(deliveryService);

    @Test
    void assignedDeliveryProducesSuccessWithoutData() {
        var event = DeliveryTestDataFactory.validOrderCardDeliveryDto();
        when(deliveryService.create(event)).thenReturn(DeliveryResponse.builder()
                .deliveryId("delivery-1")
                .status(DeliveryStatus.ASSIGNED)
                .courierId("courier-1")
                .build());

        var result = processed.process(event);

        assertThat(result.getProductId()).isEqualTo("delivery-1");
        assertThat(result.getStatus()).isEqualTo(OrderStatus.SUCCESS);
        assertThat(result.getMessage()).isEqualTo("Courier assigned");
        assertThat(result.getData()).isNull();
    }

    @Test
    void replayAfterDeliveryProgressedRemainsSuccessful() {
        var event = DeliveryTestDataFactory.validOrderCardDeliveryDto();
        when(deliveryService.create(event)).thenReturn(DeliveryResponse.builder()
                .deliveryId("delivery-1")
                .status(DeliveryStatus.IN_TRANSIT)
                .courierId("courier-1")
                .build());

        assertThat(processed.process(event).getStatus()).isEqualTo(OrderStatus.SUCCESS);
    }

    @Test
    void deliveryWithoutCourierProducesRejection() {
        var event = DeliveryTestDataFactory.validOrderCardDeliveryDto();
        when(deliveryService.create(event)).thenReturn(DeliveryResponse.builder()
                .deliveryId("delivery-1")
                .status(DeliveryStatus.NOT_COURIER)
                .build());

        var result = processed.process(event);

        assertThat(result.getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(result.getProductId()).isEqualTo("delivery-1");
    }

    @Test
    void activeDeliveryIsReturnedAsBusinessRejection() {
        var event = DeliveryTestDataFactory.validOrderCardDeliveryDto();
        when(deliveryService.create(event)).thenThrow(
                new ActiveDeliveryExistsException("Active delivery exists")
        );

        var result = processed.process(event);

        assertThat(result.getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(result.getMessage()).isEqualTo("Active delivery exists");
    }

    @Test
    void invalidRequestIsRejectedBeforeCallingService() {
        var event = DeliveryTestDataFactory.validOrderCardDeliveryDto();
        event.setOrderId(null);

        var result = processed.process(event);

        assertThat(result.getStatus()).isEqualTo(OrderStatus.REJECTED);
        verifyNoInteractions(deliveryService);
    }

    @Test
    void technicalFailureIsPropagatedForKafkaRetry() {
        var event = DeliveryTestDataFactory.validOrderCardDeliveryDto();
        when(deliveryService.create(event)).thenThrow(new IllegalStateException("Database unavailable"));

        assertThatThrownBy(() -> processed.process(event))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Database unavailable");
    }
}
