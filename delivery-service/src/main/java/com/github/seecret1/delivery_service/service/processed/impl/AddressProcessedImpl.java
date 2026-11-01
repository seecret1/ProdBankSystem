package com.github.seecret1.delivery_service.service.processed.impl;

import com.github.seecret1.delivery_service.dto.address.AddressPair;
import com.github.seecret1.delivery_service.dto.address.AddressRequest;
import com.github.seecret1.delivery_service.service.AddressService;
import com.github.seecret1.delivery_service.service.processed.AddressProcessed;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AddressProcessedImpl implements AddressProcessed {

    private final AddressService addressService;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AddressPair processOriginalAndDestinationAddresses(
            AddressRequest originAddress, AddressRequest destinationAddress
    ) {
        log.debug("Process chain original address: {} and destination address: {}",
                originAddress, destinationAddress);
        return new AddressPair(
                addressService.findOrCreate(originAddress),
                addressService.findOrCreate(destinationAddress)
        );
    }
}
