package com.github.seecret1.order_service.service.impl;

import com.github.seecret1.order_service.dto.address.AddressRequest;
import com.github.seecret1.order_service.entity.Address;
import com.github.seecret1.order_service.mapper.AddressManualMapper;
import com.github.seecret1.order_service.repository.AddressRepository;
import com.github.seecret1.order_service.service.AddressService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

    private final AddressRepository repository;

    private final AddressManualMapper mapper;

    @Transactional
    public Address findOrCreate(AddressRequest request) {
        log.info("Find address or create");
        return repository.findFirstByCountry_CodeAndCityAndAddressAndZipCodeAndDeletedFalseOrderByIdAsc(
                request.countryCode(),
                        request.city(),
                        request.address(),
                        request.zipCode()
                )
                .orElseGet(() -> {
                    log.debug("address not found, creating new address: {}", request);
                    return repository.save(mapper.toAddress(request));
                });
    }
}
