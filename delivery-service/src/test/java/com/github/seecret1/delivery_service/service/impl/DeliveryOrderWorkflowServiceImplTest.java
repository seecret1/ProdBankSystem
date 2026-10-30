package com.github.seecret1.delivery_service.service.impl;

import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.entity.CardDelivery;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.delivery_service.exception.DeliveryStatusException;
import com.github.seecret1.delivery_service.mapper.DeliveryMapper;
import com.github.seecret1.delivery_service.repository.DeliveryRepository;
import com.github.seecret1.delivery_service.utils.DeliveryTestDataFactory;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeliveryOrderWorkflowServiceImplTest {

    private static final String DELIVERY_ID = "delivery-id";

    @Mock
    private DeliveryRepository deliveryRepository;

    @Mock
    private DeliveryMapper deliveryMapper;

    @InjectMocks
    private DeliveryOrderWorkflowServiceImpl service;

    @ParameterizedTest
    @EnumSource(
            value = DeliveryStatus.class,
            names = {"PICKING_UP", "PICKED_UP", "IN_TRANSIT", "DELIVERED", "CANCELLED"}
    )
    void shouldUpdateCourierManagedStatus(DeliveryStatus status) {
        CardDelivery delivery = DeliveryTestDataFactory.defaultCardDelivery(
                DeliveryTestDataFactory.defaultRecipient()
        );
        DeliveryResponse response = DeliveryResponse.builder().status(status).build();
        when(deliveryRepository.findById(DELIVERY_ID)).thenReturn(Optional.of(delivery));
        when(deliveryMapper.toResponse(delivery)).thenReturn(response);

        DeliveryResponse result = service.updateStatusOrders(DELIVERY_ID, status);

        assertThat(result).isSameAs(response);
        assertThat(delivery.getStatus()).isEqualTo(status);
        verify(deliveryRepository).save(delivery);
    }

    @Test
    void shouldRejectStatusNotManagedByCourier() {
        CardDelivery delivery = DeliveryTestDataFactory.defaultCardDelivery(
                DeliveryTestDataFactory.defaultRecipient()
        );
        when(deliveryRepository.findById(DELIVERY_ID)).thenReturn(Optional.of(delivery));

        assertThatThrownBy(() -> service.updateStatusOrders(DELIVERY_ID, DeliveryStatus.ASSIGNED))
                .isInstanceOf(DeliveryStatusException.class)
                .hasMessage("Invalid status: ASSIGNED");

        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.CREATED);
        verify(deliveryRepository, never()).save(delivery);
        verify(deliveryMapper, never()).toResponse(delivery);
    }

    @Test
    void shouldRejectUnknownDelivery() {
        when(deliveryRepository.findById(DELIVERY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateStatusOrders(DELIVERY_ID, DeliveryStatus.PICKING_UP))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Order not found by ID: " + DELIVERY_ID);

        verify(deliveryRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
