package com.github.seecret1.delivery_service.service.impl;

import com.github.seecret1.delivery_service.dto.address.AddressRequest;
import com.github.seecret1.delivery_service.entity.Address;
import com.github.seecret1.delivery_service.mapper.AddressMapper;
import com.github.seecret1.delivery_service.repository.AddressRepository;
import com.github.seecret1.delivery_service.service.AddressService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

    private final AddressRepository addressRepository;

    private final AddressMapper addressMapper;

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Address findOrCreate(AddressRequest addressRequest) {
        return addressRepository
                .findByCityAndAddressAndCountryCodeAndDeletedFalse(
                        addressRequest.city(),
                        addressRequest.address(),
                        addressRequest.countryCode()
                )
                .orElseGet(() -> {
                    Address newAddress = addressMapper.toAddress(addressRequest);
                    return addressRepository.save(newAddress);
                });
    }
}
