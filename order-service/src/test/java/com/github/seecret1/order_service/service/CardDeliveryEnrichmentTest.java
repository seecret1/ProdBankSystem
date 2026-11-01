package com.github.seecret1.order_service.service;

import com.github.seecret1.order_service.dto.address.AddressBaseResponse;
import com.github.seecret1.order_service.dto.address.AddressRequest;
import com.github.seecret1.order_service.dto.card.CardDeliveryRequest;
import com.github.seecret1.order_service.dto.card.OrderCardDto;
import com.github.seecret1.order_service.dto.office.OfficeMainResponse;
import com.github.seecret1.order_service.dto.user.FullNameDto;
import com.github.seecret1.order_service.dto.user.PersonInfo;
import com.github.seecret1.order_service.entity.Country;
import com.github.seecret1.order_service.entity.enums.OrderStatus;
import com.github.seecret1.order_service.feign.OfficeServiceFeignClient;
import com.github.seecret1.order_service.kafka.producer.OrderDeliveryRequestKafkaProducerService;
import com.github.seecret1.order_service.mapper.AddressManualMapper;
import com.github.seecret1.order_service.mapper.OrderCardManualMapper;
import com.github.seecret1.order_service.repository.CountryRepository;
import com.github.seecret1.order_service.repository.AddressRepository;
import com.github.seecret1.order_service.entity.Address;
import com.github.seecret1.order_service.repository.OrderCardRepository;
import com.github.seecret1.order_service.service.impl.AddressServiceImpl;
import com.github.seecret1.order_service.service.processed.impl.OrderCardDeliveryProcessingImpl;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class CardDeliveryEnrichmentTest {
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void enrichesExistingDeliveryWithoutReplacingItsIdentityOrAddresses(boolean office) {
        var countries = mock(CountryRepository.class);
        var country = new Country();
        country.setCode("RUS");
        when(countries.findByCode("RUS")).thenReturn(Optional.of(country));
        var addresses = new AddressManualMapper(countries);
        var addressRepository = mock(AddressRepository.class);
        var storedAddresses = new java.util.ArrayList<Address>();
        when(addressRepository.findFirstByCountry_CodeAndCityAndAddressAndZipCodeAndDeletedFalseOrderByIdAsc(
                anyString(), anyString(), anyString(), anyString())).thenAnswer(call -> storedAddresses.stream()
                .filter(address -> address.getCountry().getCode().equals(call.getArgument(0))
                        && address.getCity().equals(call.getArgument(1))
                        && address.getAddress().equals(call.getArgument(2))
                        && address.getZipCode().equals(call.getArgument(3)))
                .findFirst());
        when(addressRepository.save(any(Address.class))).thenAnswer(call -> {
            Address address = call.getArgument(0);
            storedAddresses.add(address);
            return address;
        });
        var mapper = new OrderCardManualMapper(addresses, new AddressServiceImpl(addressRepository, addresses));
        var offices = mock(OfficeServiceFeignClient.class);
        when(offices.findMainOfficeNearestByCity()).thenReturn(new OfficeMainResponse(
                "office", "Main", "phone", "{}", true,
                new AddressBaseResponse("Origin", "123456", "Moscow", "RUS", false)));
        var repository = mock(OrderCardRepository.class);
        var producer = mock(OrderDeliveryRequestKafkaProducerService.class);
        var service = new OrderCardDeliveryProcessingImpl(offices, repository, addresses, mapper, producer);
        var event = new OrderCardDto();
        event.setDeliveryRequest(new CardDeliveryRequest(Instant.parse("2026-10-10T12:00:00Z"),
                new AddressRequest("Destination", "123456", "Moscow", "RUS")));
        var order = mapper.toEntity(event, OrderStatus.PENDING);
        var delivery = order.getOrderDelivery();
        delivery.setId("existing-delivery");
        var destination = delivery.getDestinationAddress();
        destination.setId("existing-destination");
        var person = new PersonInfo("user", new FullNameDto("First", "Last", "Middle"), "phone", null);

        service.processDeliveryCourierMethod(order, event, person, office);

        assertThat(order.getOrderDelivery()).isSameAs(delivery);
        assertThat(delivery.getId()).isEqualTo("existing-delivery");
        assertThat(delivery.getDestinationAddress()).isSameAs(destination);
        var secondOrder = mapper.toEntity(event, OrderStatus.PENDING);
        assertThat(secondOrder.getOrderDelivery().getDestinationAddress()).isSameAs(destination);
        assertThat(storedAddresses).hasSize(2);
        verify(addressRepository, times(2)).save(any(Address.class));
        assertThat(destination.getId()).isEqualTo("existing-destination");
        assertThat(delivery.getFullName().getFirstName()).isEqualTo("First");
        assertThat(delivery.getFullName().getLastName()).isEqualTo("Last");
        assertThat(delivery.getFullName().getMiddleName()).isEqualTo("Middle");
        assertThat(delivery.getContactPhone()).isEqualTo("phone");
        assertThat(delivery.getOfficeId()).isEqualTo(office ? "office" : null);
        var origin = delivery.getOriginalAddress();
        assertThat(origin.getAddress()).isEqualTo("Origin");
        origin.setId("existing-origin");

        service.processDeliveryCourierMethod(order, event, person, office);

        assertThat(order.getOrderDelivery()).isSameAs(delivery);
        assertThat(delivery.getOriginalAddress()).isSameAs(origin);
        assertThat(origin.getId()).isEqualTo("existing-origin");
        assertThat(delivery.getDestinationAddress()).isSameAs(destination);
        verify(repository, times(2)).save(order);
        verify(producer, times(2)).sendRequestWithWait(argThat(dto ->
                office ? "office".equals(dto.getOfficeId()) : dto.getOfficeId() == null));
    }
}
