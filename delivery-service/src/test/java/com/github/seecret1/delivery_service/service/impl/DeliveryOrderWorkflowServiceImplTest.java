package com.github.seecret1.delivery_service.service.impl;

import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.entity.CardDelivery;
import com.github.seecret1.delivery_service.entity.Courier;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.delivery_service.exception.DeliveryStatusException;
import com.github.seecret1.delivery_service.mapper.DeliveryMapper;
import com.github.seecret1.delivery_service.repository.DeliveryRepository;
import com.github.seecret1.delivery_service.service.CourierService;
import com.github.seecret1.delivery_service.service.DeliveryNotificationService;
import com.github.seecret1.delivery_service.utils.DeliveryTestDataFactory;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeliveryOrderWorkflowServiceImplTest {

    private static final String DELIVERY_ID = "delivery-id";
    private static final Instant PICKED_UP_AT = Instant.parse("2026-10-30T10:00:00Z");
    private static final Instant DELIVERED_AT = Instant.parse("2026-10-30T11:30:00Z");

    @Mock
    private DeliveryRepository deliveryRepository;

    @Mock
    private DeliveryMapper deliveryMapper;

    @Mock
    private CourierService courierService;

    @Mock
    private Clock clock;

    @Mock
    private DeliveryNotificationService deliveryNotificationService;

    @InjectMocks
    private DeliveryOrderWorkflowServiceImpl service;

    @ParameterizedTest
    @MethodSource("allowedTransitions")
    void shouldUpdateCourierManagedStatus(
            DeliveryStatus currentStatus,
            DeliveryStatus targetStatus
    ) {
        CardDelivery delivery = delivery(currentStatus);
        DeliveryResponse response = DeliveryResponse.builder().status(targetStatus).build();
        when(deliveryRepository.findById(DELIVERY_ID)).thenReturn(Optional.of(delivery));
        when(deliveryMapper.toResponse(delivery)).thenReturn(response);

        if (targetStatus == DeliveryStatus.PICKED_UP) {
            when(clock.instant()).thenReturn(PICKED_UP_AT);
        } else if (targetStatus == DeliveryStatus.DELIVERED) {
            delivery.setPickupDate(PICKED_UP_AT);
            when(clock.instant()).thenReturn(DELIVERED_AT);
        }

        DeliveryResponse result = service.updateStatusOrders(DELIVERY_ID, targetStatus);

        assertThat(result).isSameAs(response);
        assertThat(delivery.getStatus()).isEqualTo(targetStatus);
        verify(deliveryRepository).save(delivery);

        if (targetStatus == DeliveryStatus.PICKED_UP) {
            assertThat(delivery.getPickupDate()).isEqualTo(PICKED_UP_AT);
        }
        if (targetStatus == DeliveryStatus.DELIVERED) {
            assertThat(delivery.getDeliveredAt()).isEqualTo(DELIVERED_AT);
            assertThat(delivery.getDeliveryDuration()).isEqualTo("PT1H30M");
        }
        if (isTerminal(targetStatus)) {
            verify(courierService).release(delivery.getCourier());
        } else {
            verify(courierService, never()).release(any());
        }
    }

    @Test
    void shouldRejectStatusNotManagedByCourier() {
        CardDelivery delivery = delivery(DeliveryStatus.CREATED);
        when(deliveryRepository.findById(DELIVERY_ID)).thenReturn(Optional.of(delivery));

        assertThatThrownBy(() -> service.updateStatusOrders(DELIVERY_ID, DeliveryStatus.ASSIGNED))
                .isInstanceOf(DeliveryStatusException.class)
                .hasMessage("Invalid status: ASSIGNED");

        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.CREATED);
        verify(deliveryRepository, never()).save(delivery);
        verify(deliveryMapper, never()).toResponse(delivery);
    }

    @Test
    void shouldRejectInvalidTransition() {
        CardDelivery delivery = delivery(DeliveryStatus.DELIVERED);
        when(deliveryRepository.findById(DELIVERY_ID)).thenReturn(Optional.of(delivery));

        assertThatThrownBy(() -> service.updateStatusOrders(DELIVERY_ID, DeliveryStatus.PICKING_UP))
                .isInstanceOf(DeliveryStatusException.class)
                .hasMessage("Cannot change delivery status from DELIVERED to PICKING_UP");

        verify(deliveryRepository, never()).save(delivery);
    }

    @Test
    void shouldRejectUnknownDelivery() {
        when(deliveryRepository.findById(DELIVERY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateStatusOrders(DELIVERY_ID, DeliveryStatus.PICKING_UP))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Order not found by ID: " + DELIVERY_ID);

        verify(deliveryRepository, never()).save(any());
    }

    private static Stream<Arguments> allowedTransitions() {
        return Stream.of(
                Arguments.of(DeliveryStatus.ASSIGNED, DeliveryStatus.PICKING_UP),
                Arguments.of(DeliveryStatus.PICKING_UP, DeliveryStatus.PICKED_UP),
                Arguments.of(DeliveryStatus.PICKED_UP, DeliveryStatus.IN_TRANSIT),
                Arguments.of(DeliveryStatus.IN_TRANSIT, DeliveryStatus.DELIVERED),
                Arguments.of(DeliveryStatus.IN_TRANSIT, DeliveryStatus.FAILED),
                Arguments.of(DeliveryStatus.ASSIGNED, DeliveryStatus.CANCELLED)
        );
    }

    private CardDelivery delivery(DeliveryStatus status) {
        CardDelivery delivery = DeliveryTestDataFactory.defaultCardDelivery(
                DeliveryTestDataFactory.defaultRecipient()
        );
        Courier courier = DeliveryTestDataFactory.defaultCourier();
        delivery.setCourier(courier);
        delivery.setStatus(status);
        return delivery;
    }

    private boolean isTerminal(DeliveryStatus status) {
        return status == DeliveryStatus.DELIVERED
                || status == DeliveryStatus.FAILED
                || status == DeliveryStatus.CANCELLED;
    }
}
