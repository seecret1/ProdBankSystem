package com.github.seecret1.delivery_service.controller;

import com.github.seecret1.delivery_service.aop.CourierOnly;
import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.delivery_service.service.DeliveryOrderWorkflowService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeliveryOrderWorkflowControllerTest {

    private static final String DELIVERY_ID = "delivery-1";

    @Mock
    private DeliveryOrderWorkflowService deliveryOrderWorkflowService;

    @InjectMocks
    private DeliveryOrderWorkflowController controller;

    @Test
    void shouldUpdateDeliveryStatus() {
        DeliveryResponse response = DeliveryResponse.builder()
                .status(DeliveryStatus.PICKING_UP)
                .build();
        when(deliveryOrderWorkflowService.updateStatusOrders(
                DELIVERY_ID,
                DeliveryStatus.PICKING_UP
        )).thenReturn(response);

        var result = controller.updateStatusOrders(DELIVERY_ID, DeliveryStatus.PICKING_UP);

        assertThat(result.getBody()).isSameAs(response);
        assertThat(result.getStatusCode().is2xxSuccessful()).isTrue();
        verify(deliveryOrderWorkflowService).updateStatusOrders(
                DELIVERY_ID,
                DeliveryStatus.PICKING_UP
        );
    }

    @Test
    void shouldRestrictStatusUpdateToCourier() throws NoSuchMethodException {
        var method = DeliveryOrderWorkflowController.class.getMethod(
                "updateStatusOrders",
                String.class,
                DeliveryStatus.class
        );

        assertThat(method.isAnnotationPresent(CourierOnly.class)).isTrue();
    }
}
