package com.github.seecret1.order_service.service;

import com.github.seecret1.order_service.dto.address.AddressRequest;
import com.github.seecret1.order_service.dto.delivery.OrderCardDeliveryDto;
import com.github.seecret1.order_service.dto.user.FullNameDto;
import com.github.seecret1.order_service.entity.Address;
import com.github.seecret1.order_service.entity.OrderDelivery;
import com.github.seecret1.order_service.mapper.AddressManualMapper;
import com.github.seecret1.order_service.mapper.OrderCardManualMapper;
import com.github.seecret1.order_service.repository.AddressRepository;
import com.github.seecret1.order_service.service.impl.AddressServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class AddressServiceImplTest {
    private final AddressRepository repository = mock(AddressRepository.class);
    private final AddressManualMapper mapper = mock(AddressManualMapper.class);
    private final AddressServiceImpl service = new AddressServiceImpl(repository, mapper);
    private final AddressRequest request = new AddressRequest("Street 1", "123456", "Moscow", "RUS");

    @Test
    void reusesExistingAddressWithoutSavingOrChangingIt() {
        var existing = new Address();
        when(repository.findFirstByCountry_CodeAndCityAndAddressAndZipCodeAndDeletedFalseOrderByIdAsc(
                "RUS", "Moscow", "Street 1", "123456")).thenReturn(Optional.of(existing));
        assertThat(service.findOrCreate(request)).isSameAs(existing);
        verify(repository, never()).save(any());
        verifyNoInteractions(mapper);
    }

    @Test
    void differentPostalCodeCreatesSeparateAddress() {
        var existing = new Address();
        when(repository.findFirstByCountry_CodeAndCityAndAddressAndZipCodeAndDeletedFalseOrderByIdAsc(
                "RUS", "Moscow", "Street 1", "123456")).thenReturn(Optional.of(existing));
        var changed = new AddressRequest("Street 1", "654321", "Moscow", "RUS");
        var created = new Address();
        when(mapper.toAddress(changed)).thenReturn(created);
        when(repository.save(created)).thenReturn(created);
        assertThat(service.findOrCreate(request)).isSameAs(existing);
        assertThat(service.findOrCreate(changed)).isSameAs(created);
        verify(repository).save(created);
    }

    @Test
    void changingDeliveryAddressDoesNotMutateAddressSharedWithAnotherDelivery() {
        var resolver = mock(AddressServiceImpl.class);
        var orderMapper = new OrderCardManualMapper(mapper, resolver);
        var shared = new Address();
        shared.setAddress("Old street");
        var first = OrderDelivery.builder().destinationAddress(shared).build();
        var second = OrderDelivery.builder().destinationAddress(shared).build();
        var replacement = new Address();
        when(resolver.findOrCreate(request)).thenReturn(replacement);
        var dto = OrderCardDeliveryDto.builder().originAddress(request).destinationAddress(request)
                .fullName(new FullNameDto("First", "Last", "Middle")).build();
        orderMapper.updateOrderCardDelivery(first, dto);
        assertThat(first.getDestinationAddress()).isSameAs(replacement);
        assertThat(second.getDestinationAddress()).isSameAs(shared);
        assertThat(shared.getAddress()).isEqualTo("Old street");
        verifyNoInteractions(mapper);
    }
}
