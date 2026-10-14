package com.github.seecret1.order_service.service;

import com.github.seecret1.order_service.dto.address.AddressRequest;
import com.github.seecret1.order_service.entity.Address;
import com.github.seecret1.order_service.mapper.AddressManualMapper;
import com.github.seecret1.order_service.repository.AddressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AddressService {
    private final AddressRepository repository;
    private final AddressManualMapper mapper;

    @Transactional
    public Address findOrCreate(AddressRequest request) {
        return repository.findFirstByCountry_CodeAndCityAndAddressAndZipCodeAndDeletedFalseOrderByIdAsc(
                        request.countryCode(), request.city(), request.address(), request.zipCode())
                .orElseGet(() -> repository.save(mapper.toAddress(request)));
    }
}
