package com.github.seecret1.order_service.service;

import com.github.seecret1.order_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.order_service.dto.address.AddressRequest;
import com.github.seecret1.order_service.dto.card.CardDeliveryRequest;
import com.github.seecret1.order_service.dto.card.OrderCardDto;
import com.github.seecret1.order_service.dto.user.PersonInfo;
import com.github.seecret1.order_service.dto.address.AddressBaseResponse;
import com.github.seecret1.order_service.dto.office.OfficeResponse;
import com.github.seecret1.order_service.entity.OrderCard;
import com.github.seecret1.order_service.entity.enums.*;
import com.github.seecret1.order_service.feign.*;
import com.github.seecret1.order_service.kafka.producer.*;
import com.github.seecret1.order_service.mapper.*;
import com.github.seecret1.order_service.repository.OrderCardRepository;
import com.github.seecret1.order_service.service.impl.AddressServiceImpl;
import com.github.seecret1.order_service.service.impl.OrderCardProcessingServiceImpl;
import com.github.seecret1.order_service.service.processed.OrderCardDeliveryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.stream.Stream;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class CardOrderCreationTest {
    private final OrderInvoiceRequestKafkaProducerService invoices = mock(OrderInvoiceRequestKafkaProducerService.class);
    private final OrderMessageKafkaProducerService messages = mock(OrderMessageKafkaProducerService.class);
    private final OrderCardRepository repository = mock(OrderCardRepository.class);
    private final UserServiceFeignClient users = mock(UserServiceFeignClient.class);
    private final OfficeServiceFeignClient offices = mock(OfficeServiceFeignClient.class);
    private final OrderCardDeliveryService delivery = mock(OrderCardDeliveryService.class);
    private final OrderCardProcessingServiceImpl service = new OrderCardProcessingServiceImpl(invoices, messages,
            delivery, new KafkaProperties(), repository, users,
            offices, new OrderCardManualMapper(mock(AddressManualMapper.class), mock(AddressServiceImpl.class)));

    private OrderCardDto request(CardType type, CardReceivingMethod method) {
        var request = new OrderCardDto();
        request.setTraceId("trace");
        request.setUserId("user");
        request.setCardId("card");
        request.setCardType(type);
        request.setCardReceivingMethod(method);
        if (method == CardReceivingMethod.DELIVERY_COURIER || type == CardType.DEBIT_PERSONAL) {
            request.setDeliveryRequest(new CardDeliveryRequest(Instant.now().plusSeconds(3600),
                    new AddressRequest("Street 1", "123456", "Moscow", "RUS")));
        }
        request.setOrderType(OrderType.CARD);
        request.setCurrency("RUB");
        request.setBalance(BigDecimal.ZERO);
        return request;
    }

    @ParameterizedTest(name = "{0} via {1}")
    @MethodSource("cardAndReceivingMethods")
    void everyCardAndReceivingMethodRequestsTheCorrectInvoice(CardType type, CardReceivingMethod method) {
        var order = OrderCard.builder().id("order").traceId("trace").status(OrderStatus.PENDING).build();
        when(repository.findByTraceId("trace")).thenReturn(order);
        when(users.getPersonInfo("user")).thenReturn(new PersonInfo("user", null, "+79999999999",
                new AddressBaseResponse("street", "123456", "Moscow", "RUS", false)));
        when(offices.findOfficeByCity("Moscow")).thenReturn(java.util.List.of(
                new OfficeResponse("office", "+79999999999", "{}", true, null)));
        when(delivery.processDeliveryCourierMethod(eq(order), any(OrderCardDto.class), any(PersonInfo.class), anyBoolean()))
                .thenReturn(order);
        service.createOrder(request(type, method));
        InvoiceType expectedInvoiceType = switch (type) {
            case DEBIT -> InvoiceType.DEBIT;
            case DEBIT_PERSONAL -> InvoiceType.DEBIT_PERSONAL;
            case CREDIT -> InvoiceType.CREDIT;
        };
        if (method == CardReceivingMethod.DELIVERY_COURIER
                || (method == CardReceivingMethod.OFFICE && type == CardType.DEBIT_PERSONAL)) {
            verifyNoInteractions(invoices);
        } else {
        verify(invoices).sendWithWaitToInvoiceTopic(argThat(dto -> dto.getProductId().equals("card")
                && dto.getProductType().equals(type.name())
                && dto.getInvoiceType() == expectedInvoiceType
                && dto.getOrderId().equals("order")));
        }
        verify(repository).save(order);
        if (method == CardReceivingMethod.DELIVERY_COURIER) {
            verify(delivery).processDeliveryCourierMethod(eq(order), any(OrderCardDto.class),
                    any(PersonInfo.class), eq(false));
            verifyNoInteractions(offices);
        } else if (method == CardReceivingMethod.OFFICE && type == CardType.DEBIT_PERSONAL) {
            verify(delivery).processDeliveryCourierMethod(eq(order), any(OrderCardDto.class),
                    any(PersonInfo.class), eq(true));
            verify(offices).findOfficeByCity("Moscow");
        } else if (method == CardReceivingMethod.OFFICE) {
            verifyNoInteractions(delivery);
            verify(offices).findOfficeByCity("Moscow");
        } else {
            verifyNoInteractions(delivery, offices);
        }
    }

    @Test
    void missingPhoneRejectsOrderWithoutCreatingInvoice() {
        var order = OrderCard.builder().id("order").traceId("trace").status(OrderStatus.PENDING).build();
        when(repository.findByTraceId("trace")).thenReturn(order);
        when(users.getPersonInfo("user")).thenReturn(new PersonInfo("user", null, null, null));
        service.createOrder(request(CardType.DEBIT, CardReceivingMethod.DIGITAL));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
        verifyNoInteractions(invoices);
        verify(messages).sendWithWait(isNull(), argThat(dto -> dto.getStatus() == OrderStatus.REJECTED));
    }

    @ParameterizedTest
    @MethodSource("cardTypes")
    void missingOfficeRejectsEveryPhysicalCardWithoutCreatingInvoice(CardType type) {
        var order = OrderCard.builder().id("order").traceId("trace").status(OrderStatus.PENDING).build();
        when(repository.findByTraceId("trace")).thenReturn(order);
        when(users.getPersonInfo("user")).thenReturn(new PersonInfo("user", null, "+79999999999",
                new AddressBaseResponse("street", "123456", "Moscow", "RUS", false)));
        when(offices.findOfficeByCity("Moscow")).thenReturn(java.util.List.of());

        service.createOrder(request(type, CardReceivingMethod.OFFICE));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
        verifyNoInteractions(invoices, delivery);
        verify(messages).sendWithWait(isNull(), argThat(dto -> dto.getStatus() == OrderStatus.REJECTED));
    }

    private static Stream<Arguments> cardAndReceivingMethods() {
        return Stream.of(CardType.values()).flatMap(type ->
                Stream.of(CardReceivingMethod.values()).map(method -> Arguments.of(type, method)));
    }

    private static Stream<CardType> cardTypes() {
        return Stream.of(CardType.values());
    }
}
