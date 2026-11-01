package com.github.seecret1.delivery_service.controller;

import com.github.seecret1.delivery_service.aop.CourierOnly;
import com.github.seecret1.delivery_service.controller.privates.DeliveryOrderWorkflowController;
import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.delivery_service.service.DeliveryOrderWorkflowService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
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

    @ParameterizedTest
    @EnumSource(
            value = DeliveryStatus.class,
            names = {"PICKING_UP", "PICKED_UP", "IN_TRANSIT", "DELIVERED", "FAILED", "CANCELLED"}
    )
    void shouldExecuteDeliveryCommand(DeliveryStatus status) {
        DeliveryResponse response = DeliveryResponse.builder().status(status).build();
        when(deliveryOrderWorkflowService.updateStatusOrders(DELIVERY_ID, status))
                .thenReturn(response);

        var result = execute(status);

        assertThat(result.getBody()).isSameAs(response);
        assertThat(result.getStatusCode().is2xxSuccessful()).isTrue();
        verify(deliveryOrderWorkflowService).updateStatusOrders(DELIVERY_ID, status);
    }

    @Test
    void shouldRestrictControllerToAssignedCourier() {
        assertThat(DeliveryOrderWorkflowController.class)
                .hasAnnotation(CourierOnly.class);
    }

    private org.springframework.http.ResponseEntity<DeliveryResponse> execute(DeliveryStatus status) {
        return switch (status) {
            case PICKING_UP -> controller.startPickup(DELIVERY_ID);
            case PICKED_UP -> controller.confirmPickup(DELIVERY_ID);
            case IN_TRANSIT -> controller.startTransit(DELIVERY_ID);
            case DELIVERED -> controller.complete(DELIVERY_ID);
            case FAILED -> controller.fail(DELIVERY_ID);
            case CANCELLED -> controller.cancel(DELIVERY_ID);
            default -> throw new IllegalArgumentException("Unsupported status: " + status);
        };
    }

}
