package com.github.seecret1.delivery_service.service.impl;

import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.dto.order.OrderCardDeliveryDto;
import com.github.seecret1.delivery_service.entity.CardDelivery;
import com.github.seecret1.delivery_service.entity.Recipient;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.delivery_service.exception.ActiveDeliveryExistsException;
import com.github.seecret1.delivery_service.mapper.DeliveryMapper;
import com.github.seecret1.delivery_service.repository.DeliveryRepository;
import com.github.seecret1.delivery_service.service.CourierService;
import com.github.seecret1.delivery_service.service.DeliveryNotificationService;
import com.github.seecret1.delivery_service.service.processed.impl.AddressProcessedImpl;
import com.github.seecret1.delivery_service.service.processed.impl.RecipientProcessedImpl;
import com.github.seecret1.delivery_service.utils.DeliveryTestDataFactory;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.github.seecret1.delivery_service.utils.DeliveryTestDataFactory.TRACE_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("DeliveryService Unit Tests")
class DeliveryServiceImplTest {

    @Mock
    private RecipientProcessedImpl recipientProcessedImpl;

    @Mock
    private DeliveryRepository deliveryRepository;

    @Mock
    private DeliveryMapper deliveryMapper;

    @Mock
    private AddressProcessedImpl addressProcessedImpl;

    @Mock
    private CourierService courierService;

    @Mock
    private DeliveryNotificationService deliveryNotificationService;

    @InjectMocks
    private DeliveryServiceImpl deliveryService;

    private OrderCardDeliveryDto orderDto;
    private Recipient recipient;
    private CardDelivery cardDelivery;
    private DeliveryResponse deliveryResponse;

    @BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient().when(courierService.assignFirstAvailable())
                .thenReturn(DeliveryTestDataFactory.defaultCourier());
        orderDto = DeliveryTestDataFactory.validOrderCardDeliveryDto();
        recipient = DeliveryTestDataFactory.defaultRecipient();
        cardDelivery = DeliveryTestDataFactory.defaultCardDelivery(recipient);
        deliveryResponse = DeliveryResponse.builder()
                .deliveryId(cardDelivery.getId())
                .orderId(orderDto.getOrderId())
                .status(DeliveryStatus.ASSIGNED)
                .courierId(DeliveryTestDataFactory.COURIER_ID)
                .build();
    }

    @Test
    @DisplayName("Should create delivery successfully")
    void shouldCreateDeliverySuccessfully() {
        var addressPair = DeliveryTestDataFactory.defaultAddressPair();
        when(addressProcessedImpl.processOriginalAndDestinationAddresses(
                orderDto.getOriginAddress(), orderDto.getDestinationAddress()
        )).thenReturn(addressPair);
        when(recipientProcessedImpl.processDelivery(orderDto)).thenReturn(recipient);
        when(deliveryMapper.toEntity(
                orderDto, recipient, addressPair.origin(), addressPair.destination()
        )).thenReturn(cardDelivery);
        when(deliveryRepository.save(cardDelivery)).thenReturn(cardDelivery);
        when(deliveryMapper.toResponse(cardDelivery)).thenReturn(deliveryResponse);

        DeliveryResponse result = deliveryService.create(orderDto);

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo(DeliveryStatus.ASSIGNED);
        assertThat(result.getDeliveryId()).isEqualTo(cardDelivery.getId());

        InOrder inOrder = inOrder(
                addressProcessedImpl, recipientProcessedImpl, deliveryMapper, deliveryRepository, deliveryMapper
        );
        inOrder.verify(recipientProcessedImpl).processDelivery(orderDto);
        inOrder.verify(addressProcessedImpl).processOriginalAndDestinationAddresses(
                orderDto.getOriginAddress(), orderDto.getDestinationAddress()
        );
        inOrder.verify(deliveryMapper).toEntity(
                orderDto, recipient, addressPair.origin(), addressPair.destination()
        );
        inOrder.verify(deliveryRepository).save(cardDelivery);
        inOrder.verify(deliveryMapper).toResponse(cardDelivery);
    }

    @Test
    @DisplayName("Should return rejection when user already has an active delivery")
    void shouldReturnRejectionWhenUserAlreadyHasActiveDelivery() {
        when(recipientProcessedImpl.processDelivery(orderDto))
                .thenThrow(new ActiveDeliveryExistsException(
                        "User with userId: %s already has an active delivery",
                        orderDto.getUserId()
                ));

        assertThatThrownBy(() -> deliveryService.create(orderDto))
                .isInstanceOf(ActiveDeliveryExistsException.class)
                .hasMessageContaining("already has an active delivery");
        verify(addressProcessedImpl, never()).processOriginalAndDestinationAddresses(any(), any());
        verify(deliveryRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should propagate exception from address processing")
    void shouldPropagateExceptionFromAddressProcessing() {
        when(recipientProcessedImpl.processDelivery(orderDto)).thenReturn(recipient);
        when(addressProcessedImpl.processOriginalAndDestinationAddresses(any(), any()))
                .thenThrow(new RuntimeException("Address error"));

        assertThatThrownBy(() -> deliveryService.create(orderDto))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Address error");

        verify(recipientProcessedImpl).processDelivery(orderDto);
        verify(deliveryRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should propagate exception from recipient processing")
    void shouldPropagateExceptionFromRecipientProcessing() {
        when(recipientProcessedImpl.processDelivery(orderDto))
                .thenThrow(new RuntimeException("Recipient error"));

        assertThatThrownBy(() -> deliveryService.create(orderDto))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Recipient error");

        verify(addressProcessedImpl, never()).processOriginalAndDestinationAddresses(any(), any());
        verify(deliveryRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should propagate exception from repository save")
    void shouldPropagateExceptionFromRepositorySave() {
        var addressPair = DeliveryTestDataFactory.defaultAddressPair();
        when(addressProcessedImpl.processOriginalAndDestinationAddresses(any(), any())).thenReturn(addressPair);
        when(recipientProcessedImpl.processDelivery(orderDto)).thenReturn(recipient);
        when(deliveryMapper.toEntity(
                eq(orderDto), eq(recipient), eq(addressPair.origin()), eq(addressPair.destination())
        )).thenReturn(cardDelivery);
        when(deliveryRepository.save(cardDelivery)).thenThrow(new RuntimeException("DB error"));

        assertThatThrownBy(() -> deliveryService.create(orderDto))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("DB error");
    }

    @Test
    @DisplayName("Should assign first available courier and set delivery to ASSIGNED")
    void shouldAssignFirstAvailableCourier() {
        var courier = DeliveryTestDataFactory.defaultCourier();
        var addressPair = DeliveryTestDataFactory.defaultAddressPair();

        when(addressProcessedImpl.processOriginalAndDestinationAddresses(any(), any())).thenReturn(addressPair);
        when(recipientProcessedImpl.processDelivery(orderDto)).thenReturn(recipient);
        when(deliveryMapper.toEntity(any(), any(), any(), any())).thenReturn(cardDelivery);
        when(courierService.assignFirstAvailable()).thenReturn(courier);
        when(deliveryRepository.save(cardDelivery)).thenReturn(cardDelivery);
        when(deliveryMapper.toResponse(cardDelivery)).thenReturn(deliveryResponse);

        DeliveryResponse result = deliveryService.create(orderDto);

        assertThat(result.getStatus()).isEqualTo(DeliveryStatus.ASSIGNED);
        assertThat(cardDelivery.getCourier()).isEqualTo(courier);
        assertThat(cardDelivery.getStatus()).isEqualTo(DeliveryStatus.ASSIGNED);
        verify(courierService).assignFirstAvailable();
    }

    @Test
    @DisplayName("Should save NOT_COURIER delivery and reject order when no courier is available")
    void shouldSaveDeliveryAndRejectOrderWhenNoCourierAvailable() {
        var addressPair = DeliveryTestDataFactory.defaultAddressPair();

        when(addressProcessedImpl.processOriginalAndDestinationAddresses(any(), any())).thenReturn(addressPair);
        when(recipientProcessedImpl.processDelivery(orderDto)).thenReturn(recipient);
        when(deliveryMapper.toEntity(any(), any(), any(), any())).thenReturn(cardDelivery);
        when(courierService.assignFirstAvailable())
                .thenThrow(new com.github.seecret1.delivery_service.exception.NotActiveCouriers());
        deliveryResponse.setStatus(DeliveryStatus.NOT_COURIER);
        deliveryResponse.setCourierId(null);
        when(deliveryMapper.toResponse(cardDelivery)).thenReturn(deliveryResponse);

        var result = deliveryService.create(orderDto);
        assertThat(result.getStatus()).isEqualTo(DeliveryStatus.NOT_COURIER);
        assertThat(cardDelivery.getCourier()).isNull();
        assertThat(cardDelivery.getStatus()).isEqualTo(DeliveryStatus.NOT_COURIER);
        verify(deliveryRepository).save(cardDelivery);
    }

    @Test
    void duplicateRejectedRequestReturnsSameDeliveryWithoutAssigningAnotherCourier() {
        cardDelivery.setStatus(DeliveryStatus.NOT_COURIER);
        when(deliveryRepository.findByTraceId(TRACE_ID)).thenReturn(java.util.Optional.of(cardDelivery));
        deliveryResponse.setStatus(DeliveryStatus.NOT_COURIER);
        deliveryResponse.setCourierId(null);
        when(deliveryMapper.toResponse(cardDelivery)).thenReturn(deliveryResponse);
        var result = deliveryService.create(orderDto);
        assertThat(result.getStatus()).isEqualTo(DeliveryStatus.NOT_COURIER);
        verify(courierService, never()).assignFirstAvailable();
        verify(deliveryRepository, never()).save(any());
    }

    @Test
    void shouldReturnDeliveryTrackingByOrderId() {
        String orderId = orderDto.getOrderId();
        DeliveryResponse response = DeliveryResponse.builder()
                .deliveryId(cardDelivery.getId())
                .orderId(orderId)
                .status(cardDelivery.getStatus())
                .build();
        when(deliveryRepository.findFirstByOrderIdAndDeletedFalse(orderId))
                .thenReturn(java.util.Optional.of(cardDelivery));
        when(deliveryMapper.toResponse(cardDelivery)).thenReturn(response);

        DeliveryResponse result = deliveryService.track(orderId);

        assertThat(result).isSameAs(response);
        verify(deliveryMapper).toResponse(cardDelivery);
    }

    @Test
    void shouldReturnNotFoundWhenTrackingDeliveryDoesNotExist() {
        String orderId = "missing-order";
        when(deliveryRepository.findFirstByOrderIdAndDeletedFalse(orderId))
                .thenReturn(java.util.Optional.empty());

        assertThatThrownBy(() -> deliveryService.track(orderId))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining(orderId);
    }
}
