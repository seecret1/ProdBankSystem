package com.github.seecret1.delivery_service.mapper;

import com.github.seecret1.delivery_service.dto.BaseMessage;
import com.github.seecret1.delivery_service.dto.DeliveryResponse;
import com.github.seecret1.delivery_service.dto.address.AddressResponse;
import com.github.seecret1.delivery_service.dto.order.OrderCardDeliveryDto;
import com.github.seecret1.delivery_service.dto.user.RecipientDto;
import com.github.seecret1.delivery_service.entity.CardDelivery;
import com.github.seecret1.delivery_service.entity.Recipient;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.delivery_service.entity.enums.OrderStatus;
import com.github.seecret1.delivery_service.utils.DeliveryTestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.github.seecret1.delivery_service.utils.DeliveryTestDataFactory.ORDER_ID;
import static com.github.seecret1.delivery_service.utils.DeliveryTestDataFactory.TRACE_ID;
import static com.github.seecret1.delivery_service.utils.DeliveryTestDataFactory.USER_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("DeliveryMapper Unit Tests")
class DeliveryMapperTest {

    @Mock
    private AddressMapper addressMapper;

    @Mock
    private RecipientMapper recipientMapper;

    private DeliveryMapper deliveryMapper;

    private OrderCardDeliveryDto orderDto;
    private Recipient recipient;
    private CardDelivery cardDelivery;

    @BeforeEach
    void setUp() {
        deliveryMapper = new DeliveryMapperImpl(addressMapper, recipientMapper);
        orderDto = DeliveryTestDataFactory.validOrderCardDeliveryDto();
        recipient = DeliveryTestDataFactory.defaultRecipient();
        cardDelivery = DeliveryTestDataFactory.defaultCardDelivery(recipient);
    }

    @Test
    @DisplayName("Should map order dto to CardDelivery entity")
    void shouldMapToEntity() {
        var origin = DeliveryTestDataFactory.originAddress();
        var destination = DeliveryTestDataFactory.destinationAddress();

        CardDelivery result = deliveryMapper.toEntity(orderDto, recipient, origin, destination);

        assertThat(result.getOrderId()).isEqualTo(ORDER_ID);
        assertThat(result.getRecipient()).isEqualTo(recipient);
        assertThat(result.getOriginAddress()).isEqualTo(origin);
        assertThat(result.getDestinationAddress()).isEqualTo(destination);
        assertThat(result.getPlannedDeliveryTime()).isEqualTo(orderDto.getPlannedDeliveryTime());
        assertThat(result.getCardType()).isEqualTo(orderDto.getCardType());
        assertThat(result.getStatus()).isEqualTo(DeliveryStatus.CREATED);
        assertThat(result.getDeleted()).isFalse();
    }

    @Test
    @DisplayName("Should map CardDelivery to BaseMessage")
    void shouldMapToMessage() {
        BaseMessage result = deliveryMapper.toMessage(cardDelivery, TRACE_ID);

        assertThat(result.getTraceId()).isEqualTo(TRACE_ID);
        assertThat(result.getOrderId()).isEqualTo(ORDER_ID);
        assertThat(result.getUserId()).isEqualTo(USER_ID);
        assertThat(result.getProductId()).isEqualTo(cardDelivery.getId());
        assertThat(result.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(result.getMessage()).isEqualTo("Delivery request accepted");
        assertThat(result.getTimestamp()).isNotNull();
        assertThat(result.getData()).isInstanceOf(DeliveryResponse.class);
    }

    @Test
    @DisplayName("Should map CardDelivery to DeliveryResponse")
    void shouldMapToResponse() {
        var originResponse = new AddressResponse(
                false, cardDelivery.getOriginAddress().getCreatedAt(),
                cardDelivery.getOriginAddress().getUpdatedAt(),
                null, null, "Lenina 1", "101000", "Moscow"
        );
        var destinationResponse = new AddressResponse(
                false, cardDelivery.getDestinationAddress().getCreatedAt(),
                cardDelivery.getDestinationAddress().getUpdatedAt(),
                null, null, "Pushkina 10", "190000", "Saint Petersburg"
        );
        RecipientDto recipientDto = DeliveryTestDataFactory.defaultRecipientDto();

        when(addressMapper.fromAddress(cardDelivery.getOriginAddress())).thenReturn(originResponse);
        when(addressMapper.fromAddress(cardDelivery.getDestinationAddress())).thenReturn(destinationResponse);
        when(recipientMapper.toDto(cardDelivery.getRecipient())).thenReturn(recipientDto);

        DeliveryResponse result = deliveryMapper.toResponse(cardDelivery);

        assertThat(result.getRecipient()).isEqualTo(recipientDto);
        assertThat(result.getOriginAddress()).isEqualTo(originResponse);
        assertThat(result.getDestinationAddress()).isEqualTo(destinationResponse);
        assertThat(result.getCreatedAt()).isEqualTo(cardDelivery.getCreatedAt());
    }

    @Test
    @DisplayName("Should include courier fields in DeliveryResponse when present")
    void shouldIncludeCourierFieldsInResponse() {
        cardDelivery.setCourier(DeliveryTestDataFactory.defaultCourier());
        RecipientDto recipientDto = DeliveryTestDataFactory.defaultRecipientDto();

        when(addressMapper.fromAddress(cardDelivery.getOriginAddress())).thenReturn(
                new AddressResponse(false, null, null, null, null, "a", "z", "c")
        );
        when(addressMapper.fromAddress(cardDelivery.getDestinationAddress())).thenReturn(
                new AddressResponse(false, null, null, null, null, "a", "z", "c")
        );
        when(recipientMapper.toDto(cardDelivery.getRecipient())).thenReturn(recipientDto);

        DeliveryResponse result = deliveryMapper.toResponse(cardDelivery);

        assertThat(result.getCourierId()).isEqualTo(DeliveryTestDataFactory.COURIER_ID);
        assertThat(result.getCourierContactPhone()).isEqualTo(DeliveryTestDataFactory.COURIER_CONTACT_PHONE);
    }
}
